import sys
sys.argv=["s.py","v"]
exec(open(__file__.rsplit("/",1)[0]+"/s.py").read())
