package io.codecity.core.client;

import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.Flow;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * A reply's body as a stream that gives up when the server goes quiet or sends too much. Java's own
 * request timeout stops counting once the headers arrive.
 */
final class ReplyStream extends InputStream implements HttpResponse.BodySubscriber<Void> {
  static final class TooLargeException extends IOException {}

  private sealed interface Signal {
    record Data(List<ByteBuffer> buffers) implements Signal {}

    record End(Throwable error) implements Signal {}
  }

  private final LinkedBlockingQueue<Signal> signals = new LinkedBlockingQueue<>();
  private final long idleNanos;
  private final long maxBytes;
  private volatile Flow.Subscription subscription;
  private volatile boolean closed;
  private Iterator<ByteBuffer> buffers = List.<ByteBuffer>of().iterator();
  private ByteBuffer current = ByteBuffer.allocate(0);
  private long received;
  private boolean ended;

  ReplyStream(Duration idle, long maxBytes) {
    this.idleNanos = idle.toNanos();
    this.maxBytes = maxBytes;
  }

  /** Done at once: the reply is read as it comes, and connects even if the caller has given up. */
  @Override
  public CompletionStage<Void> getBody() {
    return CompletableFuture.completedFuture(null);
  }

  @Override
  public void onSubscribe(Flow.Subscription s) {
    subscription = s;
    if (closed) s.cancel();
    else s.request(1);
  }

  @Override
  public void onNext(List<ByteBuffer> item) {
    signals.add(new Signal.Data(item));
  }

  @Override
  public void onError(Throwable error) {
    signals.add(new Signal.End(error));
  }

  @Override
  public void onComplete() {
    signals.add(new Signal.End(null));
  }

  @Override
  public int read() throws IOException {
    byte[] one = new byte[1];
    return read(one, 0, 1) < 0 ? -1 : one[0] & 0xff;
  }

  @Override
  public int read(byte[] into, int offset, int length) throws IOException {
    if (length == 0) return 0;
    while (!current.hasRemaining()) {
      if (buffers.hasNext()) {
        current = buffers.next();
        received += current.remaining();
        if (received > maxBytes) throw new TooLargeException();
      } else if (ended || !receive()) {
        return -1;
      }
    }
    int n = Math.min(length, current.remaining());
    current.get(into, offset, n);
    return n;
  }

  /** Waits for more data. False at the end of the reply. */
  private boolean receive() throws IOException {
    Signal signal;
    try {
      signal = signals.poll(idleNanos, TimeUnit.NANOSECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new InterruptedIOException();
    }
    switch (signal) {
      case null -> throw new HttpTimeoutException("The server went quiet");
      case Signal.End end -> {
        ended = true;
        if (end.error != null) throw new IOException(end.error);
        return false;
      }
      case Signal.Data data -> {
        buffers = data.buffers.iterator();
        // One batch at a time, so a fast server can't fill the memory.
        subscription.request(1);
        return true;
      }
    }
  }

  @Override
  public void close() {
    closed = true;
    if (subscription != null) subscription.cancel();
  }
}
