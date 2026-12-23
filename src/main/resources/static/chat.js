function connect(onReady) {
  const client = new StompJs.Client({
    brokerURL: (location.protocol === 'https:' ? 'wss://' : 'ws://') + location.host + '/ws',
    reconnectDelay: 3000
  });
  client.onConnect = () => onReady(client);
  client.onStompError = f => console.error(f.headers.message);
  client.activate();
  return client;
}

function bubble(log, m, me) {
  const div = document.createElement('div');
  div.className = 'msg' + (m.sender === me ? ' mine' : '');
  div.textContent = m.content; // textContent để tránh XSS
  log.appendChild(div);
  log.scrollTop = log.scrollHeight;
}
