import sys, numpy as np
from PIL import Image, ImageDraw, ImageFilter
src, outdir = sys.argv[1], sys.argv[2]
SH=(963,1530,66)  # кнопка «поделиться» на скриншоте — закрасить
def art(name):
    im=Image.open(f'{src}/{name}.jpg').convert('RGB')
    a=np.asarray(im).astype(np.float32)
    # закрасить кнопку
    yy,xx=np.mgrid[0:a.shape[0],0:a.shape[1]]
    share=((xx-SH[0])**2+(yy-SH[1])**2)<=SH[2]**2
    lum=a.mean(axis=2)
    # оранжево-жёлтые и яркие пиксели — объект
    region=np.zeros_like(lum,bool); region[700:1570,150:1040]=True
    if name=='orbit': region[:]=False; region[650:1640,90:1100]=True
    sat=a.max(axis=2)-a.min(axis=2)
    white=(lum>170)&(sat<40)
    if name=='orbit': a[white]=0; im=Image.fromarray(a.astype(np.uint8))
    m=(lum>70)&region&~share&~white
    ys,xs=np.where(m)
    x0,x1=np.percentile(xs,[0.2,99.8]); y0,y1=np.percentile(ys,[0.2,99.8])
    cx,cy=(x0+x1)/2,(y0+y1)/2; side=max(x1-x0,y1-y0)
    return im,share,cx,cy,side,(x0,y0,x1,y1)
def build(name, art_frac):
    im,share,cx,cy,side,bb=art(name)
    a=np.asarray(im).astype(np.float32)
    a[share]=0
    a[:600]=0; a[1655:]=0   # только поле иконки: строки выше/ниже — интерфейс скриншота
    # квадрат вокруг объекта: объект занимает art_frac стороны холста 108 dp
    S=side/art_frac
    box=(int(cx-S/2),int(cy-S/2),int(cx+S/2),int(cy+S/2))
    sq=Image.fromarray(a.clip(0,255).astype(np.uint8)).crop(box).resize((432,432),Image.LANCZOS)
    b=np.asarray(sq).astype(np.float32)
    # мягкое затемнение к краям: рамка скриншота и серый фон уходят в чистый чёрный
    n=432; yy,xx=np.mgrid[0:n,0:n]; c=(n-1)/2
    r=np.sqrt(((xx-c)/c)**2+((yy-c)/c)**2)
    inner=art_frac*0.5*1.18/0.5  # радиус (в долях полуразмера), где объект ещё целиком
    fade=np.clip((1.02-r)/(1.02-min(inner,0.95)),0,1)**1.4
    b=b*fade[...,None]
    # глубокий чёрный: подавить шум фона ниже 10
    lum=b.mean(axis=2,keepdims=True)
    b=np.where(lum<10, b*(lum/10), b)
    fg=Image.fromarray(b.clip(0,255).astype(np.uint8))
    return fg
fr={'signature':0.56,'titanium':0.52,'orbit':0.56,'vault':0.57,'flow':0.52}
for k,v in fr.items():
    fg=build(k,v); fg.save(f'{outdir}/{k}_full.png')
