"""sheet.py OUT COLUMNS NAME:VIEW ... : takes every photo side by side in both games, then lays them out in order."""
import os,re,subprocess,sys
S=os.path.dirname(os.path.abspath(__file__))+'/'
out,cols,shots=sys.argv[1],int(sys.argv[2]),sys.argv[3:]
ps=[subprocess.Popen([sys.executable,S+'look.py',*s.split(':',1)],stdout=subprocess.PIPE,stderr=subprocess.STDOUT,text=True) for s in shots]
pics=[]
for s,p in zip(shots,ps):
    t=p.communicate()[0]; m=re.findall(r'(\S+/pic/\S+\.png) \|',t)
    if not m: sys.exit(f'{s}: {t}')
    pics.append(m[-1])
n=len(pics); f=''.join(f'[{i}]scale=660:-2[v{i}];' for i in range(n)); rows=[range(i,min(i+cols,n)) for i in range(0,n,cols)]
assert all(len(r)==cols for r in rows),'fill the last row'
f+=''.join(''.join(f'[v{i}]' for i in r)+(f'hstack={cols}' if cols>1 else 'null')+f'[r{k}];' for k,r in enumerate(rows))
f+=''.join(f'[r{k}]' for k in range(len(rows)))+(f'vstack={len(rows)}' if len(rows)>1 else 'null')
subprocess.run(['ffmpeg','-v','error','-y',*sum((['-i',p] for p in pics),[]),'-filter_complex',f,out],check=True); print(out)
