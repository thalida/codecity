"""views.py : reads a saved plot."""
import math,os,re,sys
S=os.path.dirname(os.path.dirname(os.path.abspath(__file__)))+'/build/'
def load(k):
    L=open(S+f'plots/{k}.txt').read().splitlines();return list(map(int,L[0].split())),{tuple(map(int,q[:3])):q[3] for q in (l.split(' ',3) for l in L[1:])}
