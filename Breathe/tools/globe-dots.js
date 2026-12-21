// Same preparation as the website's Globe3D.tsx, written as [lat*100:int16][lng*100:int16][radius in 1/10000 rad:uint8]
const W=process.argv[2]+'/',fs=require('fs');const {polygonToCells,cellToLatLng,cellToBoundary}=require(W+'node_modules/h3-js');const {feature}=require(W+'node_modules/topojson-client');
const topo=JSON.parse(fs.readFileSync(W+'public/geo/countries-110m.json','utf8'));const out=[];const rad=Math.PI/180;const by={};
const distinct=r=>new Set(r.map(p=>p.join())).size;const cells=(ps,res)=>{try{return ps.flatMap(p=>polygonToCells(p,res,true))}catch{return null}};
for(const f of feature(topo,topo.objects.countries).features){if(f.properties.name==='Antarctica')continue;
 const polys=(f.geometry.type==='Polygon'?[f.geometry.coordinates]:f.geometry.coordinates).map(p=>p.filter(r=>distinct(r)>=4)).filter(p=>p.length);if(!polys.length)continue;
 let res=3,c=cells(polys,3);if(c&&c.length<6){res=4;c=cells(polys,4)}if(c&&c.length<3){res=5;c=cells(polys,5)}if(!c||!c.length)continue;by[res]=(by[res]||0)+c.length;
 for(const id of c){const [la,ln]=cellToLatLng(id);const b=cellToBoundary(id);const r=b.reduce((s,[a,o])=>s+Math.acos(Math.min(1,Math.sin(la*rad)*Math.sin(a*rad)+Math.cos(la*rad)*Math.cos(a*rad)*Math.cos((o-ln)*rad))),0)/b.length;out.push([la,ln,r*0.28])}}
const buf=Buffer.alloc(out.length*5);out.forEach(([a,o,r],i)=>{buf.writeInt16BE(Math.round(a*100),i*5);buf.writeInt16BE(Math.round(o*100),i*5+2);buf.writeUInt8(Math.min(255,Math.max(1,Math.round(r*10000))),i*5+4)});
fs.mkdirSync('app/src/main/assets',{recursive:true});fs.writeFileSync('app/src/main/assets/globe_dots.bin',buf);console.log(out.length,by,buf.length,'max r',Math.max(...out.map(x=>x[2])));
