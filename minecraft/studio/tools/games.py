"""games.py open day|night NAME=PLOT ... [add] : opens a game with these plots of build/plots standing in it, and keeps it open for look.py.
The last word `add` leaves the other game open. `games.py close` closes both."""
import fcntl,json,os,subprocess,sys,time
from common import BUILD,MINECRAFT,java_home
S=f'{BUILD}/'; os.makedirs(S+'walk',exist_ok=True)
GAMES={'req':('day','serve'),'req2':('night','serve2')}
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
def keep(which=GAMES):
    """Reopens a game that has closed. Several scripts may ask at once, so only one of them looks at a time."""
    with open(S+'walk/lock','w') as l:
        fcntl.flock(l,fcntl.LOCK_EX)
        for r in which:
            if not running(r): print('reopening',GAMES[r][0],file=sys.stderr); start(r)
def pick(night=False):
    """The game for this time of day: day is always by day, night is the city's night, with its own light and sky."""
    keep(['req2' if night else 'req'])
    for _ in range(600):
        if ok:=[r for r in ('req2' if night else 'req',) if ready(r)]: return min(ok,key=lambda r:sum(f.endswith('.req') for f in os.listdir(f'{S}walk/{r}')))
        time.sleep(.3)
    sys.exit('no game got ready')
def close():
    for r in GAMES:
        if running(r): open(f'{S}walk/{r}/stop','w').close()
    for _ in range(200):
        if not any(map(running,GAMES)): return
        time.sleep(.2)
    sys.exit('a game did not close')
if __name__=='__main__':
    if sys.argv[1:]==['close']: close(); sys.exit()
    # open night A=B ... or open day A=B ... opens just that one; two at once slows the whole computer
    which={'night':['req2'],'day':['req']}[sys.argv[2]]; names=dict(a.split('=') for a in sys.argv[2:] if '=' in a); at={k:i*600 for i,k in enumerate(dict.fromkeys(names.values()))}
    # add as the last word: leaves the other game and its houses alone, for work beside it
    if gone:=[k for k in at if not os.path.exists(f'{S}plots/{k}.txt')]: sys.exit(f'not grown yet: {gone}')  # the game would crash on them
    beside='add' in sys.argv; old={}
    if beside:
        stands=''.join(open(f'{S}walk/{jobs}.jobs').read() for r,(_,jobs) in GAMES.items() if r not in which and running(r))
        old={a:v for a,v in json.load(open(S+'walk/houses.json')).items() if f'/{v[0]}.txt ' in stands}  # a closed game's names are free
        assert not set(old)&set(names),'names already used'
        assert not running(which[0]),'that game is already open'
    else: close()
    json.dump({**old,**{a:[k,at[k]] for a,k in names.items()}},open(S+'walk/houses.new','w')); os.replace(S+'walk/houses.new',S+'walk/houses.json')
    extra=open(S+'walk/extra.txt').read().split('\n') if os.path.exists(S+'walk/extra.txt') else []  # commands to run once everything stands
    for r,(_,jobs) in GAMES.items():
        if beside and r not in which: continue
        open(f'{S}walk/{jobs}.jobs','w').write('\n'.join([S+'walk/pic','cmd time set 3500']+[f'build {S}plots/{k}.txt {x} 0' for k,x in at.items()]+extra+[f'serve {S}walk/{r}'])+'\n')
    keep(which)
    for r in which:
        for _ in range(500):
            if ready(r): break
            time.sleep(.2)
        print(GAMES[r][0],'ready' if ready(r) else 'NOT READY')
