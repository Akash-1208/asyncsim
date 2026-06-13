const http = require('http');

const port = Number(process.env.PORT || 8081);

const server = http.createServer((req, res) => {
  const chunks = [];

  req.on('data', (chunk) => chunks.push(chunk));
  req.on('end', () => {
    const body = Buffer.concat(chunks).toString('utf8');
    const now = new Date().toISOString();

    console.log(`\n[${now}] ${req.method} ${req.url}`);
    console.log(body || '(empty body)');

    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ received: true }));
  });
});

server.listen(port, () => {
  console.log(`Callback receiver listening on http://localhost:${port}/events`);
});
