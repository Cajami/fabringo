// Prepara únicamente los PDF públicos y su índice para GitHub Releases.
import {mkdir, copyFile, readdir, stat, writeFile} from 'node:fs/promises'
import {fileURLToPath} from 'node:url'

const pdfRoot = fileURLToPath(new URL('../pdfs/', import.meta.url))
const output = fileURLToPath(new URL('../../work/cartillas-release/', import.meta.url))
await mkdir(output, {recursive:true})
const batches = []
for (const name of (await readdir(pdfRoot+'2-por-hoja')).sort()) {
  const match = /^Fabringo-(\d{7})-(\d{7})\.pdf$/.exec(name)
  if (!match) continue
  const first = Number(match[1]), last = Number(match[2])
  if (first !== batches.length*100+1 || last !== first+99) throw Error('Lote fuera de serie: '+name)
  const batch = {first,last}
  for (const n of [2,4]) {
    const path = pdfRoot+n+'-por-hoja/'+name
    const file = 'Fabringo-'+String(first).padStart(3,'0')+'-'+last+'-'+n+'xA4.pdf'
    batch['bytes'+n] = (await stat(path)).size
    await copyFile(path,output+file)
    console.log(file)
  }
  batches.push(batch)
}
if (batches.length < 2) throw Error('Faltan lotes de impresión')
await writeFile(output+'index.json', JSON.stringify(batches))
