"""games.py open day|day2|night NAME=PLOT ... [add] : opens a game with these plots of build/plots standing in it, and keeps it open for look.py.
day2 is a second game by day, to share the work out over two. Never open all three.
The last word `add` leaves the other game open and only reopens this one. `games.py close` closes both."""
import fcntl,json,os,shutil,subprocess,sys,time
from common import BUILD,MINECRAFT,java_home
S=f'{BUILD}/'; os.makedirs(S+'walk',exist_ok=True)
GAMES={'req':('day','serve'),'req2':('night','serve2'),'req3':('day2','serve3')}
def running(r): return f'{S}gradle-{GAMES[r][0]} ' in subprocess.run(['ps','ax','-o','command'],capture_output=True,text=True).stdout
def ready(r):
    """Whether every house stands in it, so no photo comes too early."""
    app,jobs=GAMES[r]
    try: log=open(f'{S}{app}.log').read(); want=[l.split()[1] for l in open(f'{S}walk/{jobs}.jobs') if l.startswith('build ')]
    except FileNotFoundError: return False
    return running(r) and all(f'PHOTO built {w} ' in log for w in want)
def start(r):
    app,jobs=GAMES[r]; d=f'{S}walk/{r}/'; os.makedirs(d,exist_ok=True)
    for f in os.listdir(d):
        if f=='stop': os.remove(d+f)
    subprocess.Popen(['./gradlew','--no-daemon','--project-cache-dir',f'{S}gradle-{app}','-Pstudio',f':studio:{app}:runClientGameTest',f'-Pjobs={S}walk/{jobs}.jobs'],cwd=MINECRAFT,
        env={**os.environ,'JAVA_HOME':java_home()},stdin=subprocess.DEVNULL,stdout=open(f'{S}{app}.log','w'),stderr=subprocess.STDOUT,start_new_session=True)
    for _ in range(50):
        if running(r): return
        time.sleep(.2)
def keep(which):
    """Reopens a game that has closed. Several scripts may ask at once, so only one of them looks at a time."""
    with open(S+'walk/lock','w') as l:
        fcntl.flock(l,fcntl.LOCK_EX)
        for r in which:
            if not running(r): print('reopening',GAMES[r][0],file=sys.stderr); start(r)
def pick(home,night=False,stands=None):
    """The game to photograph a house in: night is the city's night, with its own light and sky, and by day it is the one the house stands in.
    stands: the house's line in a game's list; a game without it has something else in that spot."""
    r='req2' if night else 'req' if home=='req2' else home
    if stands and stands not in open(f'{S}walk/{GAMES[r][1]}.jobs').read().split('\n'): r=home
    keep([r])
    for _ in range(1600):
        if ready(r): return r
        time.sleep(.3)
    sys.exit('no game got ready')
def close(which=GAMES):
    for r in which:
        if running(r): open(f'{S}walk/{r}/stop','w').close()
    for _ in range(200):
        if not any(map(running,which)): return
        time.sleep(.2)
    # A game that crashed while building never reads the note, and would stay on screen frozen.
    for r in which: subprocess.run(['pkill','-9','-f',f'fabric.client.gametest.*{S}walk/{GAMES[r][1]}.jobs']); subprocess.run(['pkill','-9','-f',f'{S}gradle-{GAMES[r][0]} '])
    time.sleep(1)
    if any(map(running,which)): sys.exit('a game did not close')
if __name__=='__main__':
    if sys.argv[1:]==['close']: close(); sys.exit()
    # open night A=B ... or open day A=B ... opens just that one; two at once slows the whole computer
    which=[r for r,(app,_) in GAMES.items() if app==sys.argv[2]]; names=dict(a.split('=') for a in sys.argv[2:] if '=' in a); at={k:i*600 for i,k in enumerate(dict.fromkeys(names.values()))}
    # add as the last word: leaves the other game and its houses alone, for work beside it
    if gone:=[k for k in at if not os.path.exists(f'{S}plots/{k}.txt')]: sys.exit(f'not grown yet: {gone}')  # the game would crash on them
    beside='add' in sys.argv; old={}
    if beside:
        close(which)
        stands=''.join(open(f'{S}walk/{jobs}.jobs').read() for r,(_,jobs) in GAMES.items() if r not in which and running(r))
        old={a:v for a,v in json.load(open(S+'walk/houses.json')).items() if f'/{v[0]}.txt ' in stands}  # a closed game's names are free
        assert not set(old)&set(names),'names already used'
    else: close(); shutil.rmtree(S+'walk/pic',ignore_errors=True)  # nobody else is looking, and they pile up fast
    json.dump({**old,**{a:[k,at[k],which[0]] for a,k in names.items()}},open(S+'walk/houses.new','w')); os.replace(S+'walk/houses.new',S+'walk/houses.json')
    extra=open(S+'walk/extra.txt').read().split('\n') if os.path.exists(S+'walk/extra.txt') else []  # commands to run once everything stands
    for r,(_,jobs) in GAMES.items():
        if beside and r not in which: continue
        for f in os.listdir(f'{S}walk/{r}') if os.path.isdir(f'{S}walk/{r}') else (): os.remove(f'{S}walk/{r}/{f}')
        open(f'{S}walk/{jobs}.jobs','w').write('\n'.join([S+'walk/pic','cmd time set 3500']+[f'build {S}plots/{k}.txt {x} 0' for k,x in at.items()]+extra+[f'serve {S}walk/{r}'])+'\n')
    keep(which)
    for r in which:
        for _ in range(500):
            if ready(r): break
            time.sleep(.2)
        print(GAMES[r][0],'ready' if ready(r) else 'NOT READY')
