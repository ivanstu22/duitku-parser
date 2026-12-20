importScripts("engine.js");
self.onmessage = ({ data }) =>
  self.postMessage(self.parseNotification(...data));
