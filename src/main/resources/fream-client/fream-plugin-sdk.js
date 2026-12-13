/*
 * Fream plugin SDK, client part, copy this file into your plugin's fream-client/ folder and load it in each page:
 *   <script src="fream-plugin-sdk.js"></script>
 *   <script>FreamPlugin.connect().then((fream) => {  });</script>
 *
 * Your pages run in a sandboxed frame, everything goes through this object:
 *   fream.info                          plugin id, version, slot, context, e.g. {gameId}, locale, user, theme
 *   fream.api(path, {method, body})     your own backend: /api/plugins/<id><path>, with the user's login
 *   fream.http(url, {method, headers, body})   addresses from "network" in plugin.json only
 *   fream.hasPermission(key)            a right of the user, e.g. "plugin.<id>.something"
 *   fream.settings.get('user'|'device') / fream.settings.set('user'|'device', object)
 *   fream.toast(title, body)            a notification in the client
 *   fream.navigate('page' | '/screens/')
 *   fream.on('message', ({type, payload}) => )   messages your backend sends with PluginMessenger
 *   fream.native.start() / .send(value) / .stop(), fream.on('native', (value) => )   level native only: your program
 * Theme values: CSS variables --fream-bg, --fream-text, --fream-accent are set on :root
 */
(function () {
    'use strict';
    var pending = {};
    var nextId = 1;
    var listeners = {};
    var ready = null;

    /**
     * Posts a message to Fream
     * @param message: object message
     */
    function send(message) {
        message.fream = 1;
        window.parent.postMessage(message, '*');
    }

    /**
     * Calls a bridge method
     * @param method: string method
     * @param params: object parameters
     * @return Promise of the result
     */
    function call(method, params) {
        return ready.then(function () {
            return new Promise(function (resolve, reject) {
                var id = nextId++;
                pending[id] = { resolve: resolve, reject: reject };
                send({ type: 'call', id: id, method: method, params: params || {} });
            });
        });
    }

    /**
     * Sends the page height
     */
    function reportHeight() {
        send({ type: 'resize', height: Math.ceil(document.documentElement.scrollHeight) });
    }

    window.FreamPlugin = {
        connect: function () {
            if (ready) return ready;
            ready = new Promise(function (resolve) {
                window.addEventListener('message', function (event) {
                    if (event.source !== window.parent) return;
                    var data = event.data;
                    if (!data || data.fream !== 1) return;
                    if (data.type === 'init') {
                        var tokens = data.theme || {};
                        Object.keys(tokens).forEach(function (k) { document.documentElement.style.setProperty(k, tokens[k]); });
                        var api = {
                            info: data,
                            api: function (path, options) {
                                options = options || {};
                                return call('api.request', { path: path, method: options.method, body: options.body }).then(function (r) {
                                    var json = null;
                                    try { json = JSON.parse(r.body); } catch (e) { /* not JSON */ }
                                    return { status: r.status, body: r.body, json: json };
                                });
                            },
                            http: function (url, options) {
                                options = options || {};
                                return call('http.request', { url: url, method: options.method, headers: options.headers, body: options.body });
                            },
                            hasPermission: function (key) { return call('permissions.has', { key: key }); },
                            settings: {
                                get: function (scope) { return call('settings.get', { scope: scope || 'user' }); },
                                set: function (scope, value) { return call('settings.set', { scope: scope || 'user', value: value }); }
                            },
                            toast: function (title, body) { return call('toast', { title: title, body: body }); },
                            navigate: function (to) { return call('navigate', { to: to }); },
                            on: function (name, fn) { (listeners[name] = listeners[name] || []).push(fn); },
                            native: {
                                start: function () { return call('native.start', {}); },
                                send: function (message) { return call('native.send', { message: message }); },
                                stop: function () { return call('native.stop', {}); }
                            }
                        };
                        if (window.ResizeObserver) new ResizeObserver(reportHeight).observe(document.documentElement);
                        reportHeight();
                        resolve(api);
                    } else if (data.type === 'result' && pending[data.id]) {
                        var p = pending[data.id];
                        delete pending[data.id];
                        if ('error' in data && data.error !== undefined) p.reject(new Error(data.error)); else p.resolve(data.result);
                    } else if (data.type === 'event') {
                        (listeners[data.name] || []).forEach(function (fn) { try { fn(data.data); } catch (e) { console.error(e); } });
                    }
                });
                send({ type: 'hello' });
            });
            return ready;
        }
    };
})();
