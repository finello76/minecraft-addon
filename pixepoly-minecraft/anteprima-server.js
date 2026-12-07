// Piccolo server statico per provare in locale la cartella sito/ come se fosse pixepoly.com.
// Uso: node anteprima-server.js   poi apri http://localhost:8137/minecraft/
const http = require('http');
const fs = require('fs');
const path = require('path');
const radice = path.join(__dirname, 'sito');
const tipi = { '.html': 'text/html; charset=utf-8', '.png': 'image/png', '.jpg': 'image/jpeg', '.zip': 'application/zip', '.js': 'text/javascript', '.css': 'text/css', '.ico': 'image/x-icon' };
http.createServer((req, res) => {
  let p = decodeURIComponent(new URL(req.url, 'http://x').pathname);
  if (p.endsWith('/')) p += 'index.html';
  const f = path.normalize(path.join(radice, p));
  if (!f.startsWith(radice)) { res.writeHead(403); return res.end(); }
  fs.readFile(f, (err, dati) => {
    if (err) { res.writeHead(404); return res.end('non trovato'); }
    res.writeHead(200, { 'Content-Type': tipi[path.extname(f)] || 'application/octet-stream' });
    res.end(dati);
  });
}).listen(8137, () => console.log('http://localhost:8137/minecraft/'));
