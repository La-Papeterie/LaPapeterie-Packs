// node tools/enceinte_faces.js <modele.json>  -> tools/enceinte_faces.tsv (faces du modèle pour EnceinteGen)
const fs=require('fs'),m=require(require('path').resolve(process.argv[2]));
const out=[];for(const e of m.elements){const r=e.rotation&&e.rotation.angle?e.rotation:null;for(const [k,f] of Object.entries(e.faces))out.push([e.name,k,...f.uv,...e.from,...e.to,r?r.angle:0,r?r.origin[0]:0,r?r.origin[1]:0,f.rotation||0].join('\t'))}
fs.writeFileSync(__dirname+'/enceinte_faces.tsv',out.join('\n')+'\n');
