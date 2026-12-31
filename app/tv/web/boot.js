// Keep this preflight readable even by engines unable to parse the bundle.
(function () {
  var hint = document.getElementById('hint')
  function incompatible() {
    hint.textContent = 'Actualiza el sistema de tu TV para usar Fabringo o prueba con otro dispositivo.'
  }
  if (!window.AudioContext || !window.fetch || !window.AbortController ||
      !window.crypto || !window.crypto.getRandomValues || !window.WebSocket ||
      !document.createElement('canvas').getContext('2d')) {
    incompatible()
    return
  }
  var script = document.createElement('script')
  script.src = './tv.js'
  script.onerror = incompatible
  function startupError() {
    if (!window.receiverReady) incompatible()
  }
  window.addEventListener('error', startupError)
  script.onload = function () {
    window.removeEventListener('error', startupError)
    startupError()
  }
  document.head.appendChild(script)
})()
