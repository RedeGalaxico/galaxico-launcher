"""Gera variantes de arte para o cliente. Execute com a pasta dos ZIPs e, se houver, o JAR com aliases."""
from pathlib import Path
import argparse, collections, json, zipfile as z
parser=argparse.ArgumentParser()
parser.add_argument("packs",type=Path)
parser.add_argument("--aliases",type=Path)
parser.add_argument("--saida",type=Path,default=Path(__file__).resolve().parent/"resources/assets/galaxico/hud-res")
args=parser.parse_args()
import hashlib,io
# Manter mais amostras quando houver traços finos repetidos, como rótulos.
from PIL import Image
import numpy as np
def escrita(img):
 pix=np.asarray(img.convert('RGBA'),dtype=np.int32)
 lum=pix[:,:,:3].max(axis=2)*pix[:,:,3]//255
 x=np.diff(lum,axis=1)>36
 n=min(x.shape[1],45)
 acc=np.pad(np.cumsum(x,axis=1,dtype=np.int32),((0,0),(1,0)))
 return np.count_nonzero((acc[:,n:]-acc[:,:-n])>=3)>=6
al={}
if args.aliases:
 with z.ZipFile(args.aliases) as j:
  al={r[1]:r[3] for r in (q.split('\t') for q in j.read('assets/galaxico/fontes-testes/aliases.tsv').decode().splitlines())}
data={};refs=collections.defaultdict(set)
for f in sorted(args.packs.glob('*.zip')):
 t=z.ZipFile(f)
 for k in t.namelist():
  if k.endswith('.png') and '/textures/' in k:data[k]=t
  if '/font/' not in k or not k.endswith('.json'):continue
  for r in json.loads(t.read(k)).get('providers',[]):
   if 'chars' not in r:continue
   path='assets/'+r['file'].replace(':','/textures/');path=al.get(path,path)
   chars=''.join(r['chars']).replace('\0','')
   ok=k.startswith('assets/galaxico') and all(0xe000<=ord(ch)<=0xf8ff or ord(ch)>=0xf0000 for ch in chars)
   refs[path].add((len(r['chars'][0]),len(r['chars']),r.get('height',8),ok))
out=args.saida
for nivel in ('media','baixa'):(out/nivel).mkdir(parents=True,exist_ok=True)
from hud_complemento import preservar_rotulos

stats=[0,0,0];rows=[];seen=set();cells=0
def width(im,x,y,w,h):
 box=im.crop((x,y,x+w,y+h)).getbbox()
 return box[2] if box else 0
# Cada arquivo só aceita uma grade. O tamanho lógico e o avanço devem permanecer invariáveis.
for path,conf in sorted(refs.items()):
 if path not in data or len(conf)!=1:continue
 nx,ny,h,ok=next(iter(conf))
 if not ok or h<12:continue
 png=data[path].read(path)
 if not png.startswith(b'\x89PNG'):continue
 key=hashlib.sha256(png).hexdigest()
 if key in seen:continue
 seen.add(key)
 im=Image.open(io.BytesIO(png)).convert('RGBA')
 w=im.width//nx;y=im.height//ny
 if im.width%nx or im.height%ny or y%h or w<16:continue
 scale=y//h
 if scale<2 or w%scale:continue
 alpha=im.getchannel('A')
 orig=w*y*nx*ny*4
 factors=[2 if scale%2==0 and scale>=4 else 1,scale]
 stats[0]+=orig
 row=[key,path,str(orig)]
 for n,d in enumerate(factors,1):
  if d==1:
   stats[n]+=orig;row.append('1');continue
  size=(im.width//d,im.height//d)
  reduced=im.resize(size,Image.Resampling.BOX)
  ra=reduced.getchannel('A')
  r=scale//d
  for i in range(nx):
   for v in range(ny):
    x0=i*w; y0=v*y
    xx=x0//d;yy=y0//d
    old=width(alpha,x0,y0,w,y)
    new=width(ra,xx,yy,w//d,y//d)
    advance=(2*old+scale)//(2*scale)
    if (2*new+r)//(2*r)!=advance:
     edge=xx+advance*r
     if new>advance*r:reduced.paste((0,0,0,0),(edge,yy,xx+w//d,yy+y//d))
     elif advance:reduced.putpixel((edge-1,yy),(0,0,0,1))
     assert (2*width(reduced.getchannel('A'),xx,yy,w//d,y//d)+r)//(2*r)==advance
    cells+=1
  if n==1 and 'diario_fotos' not in path and escrita(reduced):
   factors[1]=d
  reduced=preservar_rotulos(path, im, reduced, scale, nx, ny)
  d=im.width//reduced.width
  destino=out/('media' if n==1 else 'baixa')/(key+'.png')
  # NativeImage.read(byte[]) também reserva inteiros para o decodificador
  # no MemoryStack. Evitar PNGs que quase esgotam a pilha padrão de 64 KiB.
  for nivel in (3,6,9,1):
   reduced.save(destino,compress_level=nivel)
   if not 65472 <= destino.stat().st_size <= 65536:break
  else:raise ValueError(f"PNG no limite da pilha do LWJGL: {destino}")
  stats[n]+=orig//(d*d);row.append(str(d))
 rows.append(row)
from hud_complemento import complemento
totais={key:[int(size),int(size)//int(d1)**2,int(size)//int(d2)**2] for key,_,size,d1,d2 in rows}
for key,(path,*custos) in complemento(args.packs,out).items():
 if custos[0]==custos[2]:totais.pop(key,None)
 else:totais[key]=custos
print(len(totais),list(map(sum,zip(*totais.values()))),cells,flush=True)
assert rows, 'Pilha sem arte de HUD reconhecida'
