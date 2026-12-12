const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const envFile = path.join(__dirname, '.env');
if (fs.existsSync(envFile)) for (const line of fs.readFileSync(envFile, 'utf8').split(/\r?\n/)) {
  const m = line.match(/^\s*([A-Z_]+)\s*=\s*(.*?)\s*$/);
  if (m && !process.env[m[1]]) process.env[m[1]] = m[2].replace(/^['"]|['"]$/g, '');
}
const root = path.join(__dirname, 'public');
const mime = {'.html':'text/html; charset=utf-8','.css':'text/css; charset=utf-8','.js':'text/javascript; charset=utf-8'};
function json(res, status, data) { res.writeHead(status, {'Content-Type':'application/json; charset=utf-8','Cache-Control':'no-store','X-Content-Type-Options':'nosniff'}); res.end(JSON.stringify(data)); }
const server = http.createServer((req,res) => {
  const url = new URL(req.url, 'http://localhost');
  if (req.method === 'POST' && url.pathname === '/api/chat') {
    if (!process.env.OPENAI_API_KEY) return json(res,503,{error:'Configure OPENAI_API_KEY no arquivo .env para ativar o chat.'});
    let raw=''; req.on('data', chunk => { raw += chunk; if(raw.length > 64000) req.destroy(); });
    req.on('end', async () => {
      try {
        const body=JSON.parse(raw||'{}');
        if(!Array.isArray(body.messages)||!body.messages.length||body.messages.length>40) return json(res,400,{error:'Envie uma conversa com até 40 mensagens.'});
        const messages=body.messages.map(m=>{if(!m||!['user','assistant'].includes(m.role)||typeof m.content!=='string') throw Error('Mensagem inválida.'); return {role:m.role,content:m.content.slice(0,8000)};});
        const upstream=await fetch('https://api.openai.com/v1/responses',{method:'POST',headers:{Authorization:`Bearer ${process.env.OPENAI_API_KEY}`,'Content-Type':'application/json'},body:JSON.stringify({model:process.env.OPENAI_MODEL||'gpt-4.1-mini',instructions:'Você é Dexter, um assistente de IA amigável, claro e útil. Responda em português, a menos que a pessoa peça outro idioma. Explique com linguagem simples.',input:messages,max_output_tokens:1200})});
        const data=await upstream.json();
        if(!upstream.ok) return json(res,502,{error:data?.error?.message||'Não foi possível falar com o serviço de IA.'});
        const answer=(data.output||[]).flatMap(x=>x.content||[]).filter(x=>x.type==='output_text').map(x=>x.text).join('\n').trim();
        if(!answer) return json(res,502,{error:'A IA não retornou uma resposta. Tente novamente.'});
        json(res,200,{answer});
      } catch(e) { json(res,400,{error:e instanceof SyntaxError?'A mensagem enviada não está em formato válido.':e.message||'Erro ao processar.'}); }
    }); return;
  }
  if(req.method!=='GET'&&req.method!=='HEAD') return json(res,405,{error:'Método não permitido.'});
  let name; try{name=decodeURIComponent(url.pathname==='/'?'/index.html':url.pathname)}catch{return json(res,400,{error:'Caminho inválido.'})}
  const file=path.resolve(root,'.'+name); if(!file.startsWith(root+path.sep)) return json(res,404,{error:'Não encontrado.'});
  fs.readFile(file,(e,data)=>{if(e){res.writeHead(404,{'Content-Type':'text/plain; charset=utf-8'});return res.end('Não encontrado')}res.writeHead(200,{'Content-Type':mime[path.extname(file)]||'application/octet-stream','X-Content-Type-Options':'nosniff'});res.end(req.method==='HEAD'?undefined:data)});
});
const port=Number(process.env.PORT)||3000; server.listen(port,'0.0.0.0',()=>console.log(`Dexter disponível em http://localhost:${port}`));
