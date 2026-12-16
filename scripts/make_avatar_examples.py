#!/usr/bin/env python3
"""Create original triangular sample geometry, no dependencies or external files."""
from pathlib import Path
ROOT=Path(__file__).resolve().parent.parent/'assets/examples'
class Obj:
    def __init__(self):
        self.lines=['# SYNBIOS original sample. Y up, front +Z.'];self.n=0
    def oct(self,group,center,scale):
        self.lines.append('g '+group)
        x,y,z=center;a,b,c=scale
        for p in [(x+a,y,z),(x-a,y,z),(x,y+b,z),(x,y-b,z),(x,y,z+c),(x,y,z-c)]:
            self.lines.append('v %.4f %.4f %.4f'%p)
        for f in [(0,2,4),(2,1,4),(1,3,4),(3,0,4),(2,0,5),(1,2,5),(3,1,5),(0,3,5)]:
            self.lines.append('f '+' '.join(str(self.n+i+1) for i in f))
        self.n+=6
    def save(self,name):
        ROOT.mkdir(parents=True,exist_ok=True)
        (ROOT/name).write_text('\n'.join(self.lines)+'\n',encoding='utf-8')
head=Obj()
head.oct('body',(0,.10,0),(.76,.87,.57))
head.oct('trim',(0,-.74,-.04),(.66,.28,.36))
for side in [-1,1]:
    head.oct('trim',(side*.67,.18,-.03),(.19,.4,.2))
    head.oct('eyes',(side*.30,.23,.46),(.22,.13,.22))
head.oct('mouth',(0,-.25,.39),(.20,.055,.12))
head.oct('accent',(0,.61,.30),(.12,.19,.14))
head.save('Prism-Companion.obj')
cat=Obj()
cat.oct('body',(0,-.38,0),(.57,.67,.45))
cat.oct('body',(0,.25,.13),(.69,.59,.51))
for side in [-1,1]:
    cat.oct('trim',(side*.48,.77,.10),(.23,.45,.22))
    cat.oct('eyes',(side*.29,.31,.52),(.13,.12,.13))
    cat.oct('trim',(side*.31,-.90,.25),(.24,.17,.26))
cat.oct('accent',(0,.07,.52),(.08,.065,.12))
cat.oct('tail',(.63,-.23,-.22),(.29,.6,.2))
cat.save('Prism-Familiar.obj')
