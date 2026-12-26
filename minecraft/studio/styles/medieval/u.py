import sys
sys.argv=["s.py","u"]
exec(open(__file__.rsplit("/",1)[0]+"/s.py").read())
