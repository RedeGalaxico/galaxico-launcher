from pathlib import Path
import base64, csv,sys,struct,math,hashlib,io,json
import numpy as np
def gerar(d, prop, out):
 sys.path.insert(0,str(d))
 import dados
 from raster_objeto import Scene,FACES
 out.mkdir(parents=True,exist_ok=True)
 props=dict(l.split('=',1) for l in prop.read_text(encoding='utf8').splitlines() if '=' in l)
 tabela={}
 with (d/'associacoes.tsv').open(encoding='utf-8-sig') as f:
  rows=list(csv.DictReader(f,delimiter='\t'))
 for r in rows:
  k=r['chave'];file=Path(r['fonte'])
  if not k.startswith(('npc/','nave/','fauna/')):continue
  if hashlib.sha256(file.read_bytes()).hexdigest()!=r['sha256']:raise ValueError(k)
  nome=r['imagem'];npc=k.startswith('npc/');ship=k.startswith('nave/')
  cena=Scene(file)
  geo=cena.geometry('' if ship else 'idle',0)
  tex=cena.model['textures']
  width,height=(cena.model['resolution'][n] for n in ('width','height'))
  pts=np.concatenate([p for c,p in geo]);lo=pts.min(0);hi=pts.max(0);center=(hi+lo)/2
  yaw=(-15 if npc else 37 if ship else -26)
  pitch=(-4 if npc else 20 if ship else 12)
  if npc:
   scale=min(187/(hi[1]-lo[1]),134/(hi[0]-lo[0]))
   center[1]=hi[1]-48/scale
  else:
   from raster_objeto import R
   p=(pts-center)@(R([pitch,0,0])@R([0,yaw,0]))[:3,:3].T
   scale=min(130/np.ptp(p[:,0]),93/np.ptp(p[:,1]))
   center+=((p.max(0)+p.min(0))/2)@(R([pitch,0,0])@R([0,yaw,0]))[:3,:3]
  data=io.BytesIO();count=0
  for obj,p in geo:
   mesh=obj.get('type')=='mesh'
   if mesh:index={v:i for i,v in enumerate(obj['vertices'])}
   xyz=(p-center)*scale
   for side,face in obj['faces'].items():
    mat=face.get('texture')
    if mat is None:continue
    uv=face['uv']
    if mesh:
     ids=face['vertices'];points=[index[i] for i in ids];uvs=[uv[i] for i in ids]
    else:
     points=FACES[side];x,y,X,Y=uv
     uvs=[(x,y),(x,Y),(X,Y),(X,y)]
     rot=int(face.get('rotation',0))//90
     if rot:uvs=uvs[-rot:]+uvs[:-rot]
    verts=[struct.pack('>5f',*xyz[i],v[0]/width,v[1]/height) for i,v in zip(points,uvs)]
    for j in range(1,len(verts)-1):
     data.write(bytes([int(mat)])+verts[0]+verts[j]+verts[j+1]);count+=1
  with (out/(nome+'.mesh')).open('wb') as f:
   f.write(struct.pack('>iffi',count,math.radians(yaw),math.radians(pitch),len(tex)))
   for t in tex:
    blob=base64.b64decode(t['source'].split(',')[1])
    f.write(struct.pack('>i',len(blob)));f.write(blob)
   f.write(data.getvalue())
  glyph=props['arte/'+k]
  tabela[glyph]=nome
  print(k,count,flush=True)
 (out/'indice.tsv').write_text(''.join(f'{v}\t{k}\n' for k,v in tabela.items()),encoding='utf8')
 print('associações',sum(v in tabela for k,v in props.items() if k.startswith('arte/missao/')),len(tabela))
if __name__=='__main__':gerar(*map(Path,sys.argv[1:]))