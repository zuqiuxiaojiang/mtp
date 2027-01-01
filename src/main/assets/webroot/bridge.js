/* ============================================================
 *  bridge.js —— 数据读写桥接层（无同步XHR版，兼容MT WebView）
 * ============================================================ */
(function (global) {
  'use strict';

  var STORE_KEY = 'production_data_v1';
  var FACTORY_KEY = 'production_factory_v1';
  var SIG_KEY = 'aw_data_sig';
  var CLEAR_KEY = 'aw_cleared';
  var FIELDS = ['日期', '班组', '类型', '蒸汽消耗', '糖浆加量', '水消耗', '电消耗', '水分'];
  var NUM_FIELDS = ['蒸汽消耗', '糖浆加量', '水消耗', '电消耗', '水分'];
  var API_DATA = '/api/data';
  var _data = [];
  var _fileOK = true;
  var _listeners = [];

  function cleanNumLocal(v) {
    if (v === null || v === undefined) return null;
    if (typeof v === 'number') return isNaN(v) ? null : v;
    if (typeof v !== 'string') return null;
    var s = v.trim().replace(/^["'‘’“”]+|["'‘’“”]+$/g, '').replace(/[,，]/g, '');
    var m = s.match(/^-?\d+(\.\d+)?/);
    return m ? parseFloat(m[0]) : null;
  }
  function normalize(rec) {
    var out = {};
    for (var i = 0; i < FIELDS.length; i++) {
      var k = FIELDS[i], v = rec && rec[k] !== undefined ? rec[k] : null;
      if (NUM_FIELDS.indexOf(k) >= 0) out[k] = (v === '' || v === undefined) ? null : cleanNumLocal(v);
      else out[k] = (v === null || v === undefined) ? '' : String(v).trim();
    }
    return out;
  }
  function lsGet(key) { try { var s = localStorage.getItem(key); return s ? JSON.parse(s) : null; } catch (e) { return null; } }
  function lsSet(key, val) { try { localStorage.setItem(key, JSON.stringify(val)); return true; } catch (e) { return false; } }
  function lsRemove(k) { try { localStorage.removeItem(k); } catch (e) {} }

  function captureFactory() {
    try {
      var raw = (typeof PRODUCTION_DATA !== 'undefined' && PRODUCTION_DATA) ? PRODUCTION_DATA : [];
      return JSON.parse(JSON.stringify(raw));
    } catch (e) { return []; }
  }
  function sigOf(arr) {
    try {
      var list = arr || [], n = list.length;
      var head = n ? ((list[0]['日期'] || '') + '|' + (list[0]['班组'] || '')) : '';
      var tail = n > 1 ? ((list[n - 1]['日期'] || '') + '|' + (list[n - 1]['班组'] || '')) : '';
      return n + ':' + head + ':' + tail;
    } catch (e) { return '0:'; }
  }

  function fileLoadAsync(cb) {
    if (!_fileOK) { cb(null); return; }
    try {
      var x = new XMLHttpRequest();
      x.open('GET', API_DATA, true);
      x.onreadystatechange = function () {
        if (x.readyState !== 4) return;
        if (x.status >= 200 && x.status < 300) {
          try { var a = JSON.parse(x.responseText || '[]'); cb(Array.isArray(a) ? a : null); }
          catch (e) { cb(null); }
        } else { _fileOK = false; cb(null); }
      };
      x.onerror = function () { _fileOK = false; cb(null); };
      x.send(null);
    } catch (e) { _fileOK = false; cb(null); }
  }
  function fileSave(arr) {
    if (!_fileOK) return false;
    try {
      var x = new XMLHttpRequest();
      x.open('POST', API_DATA, true);
      x.setRequestHeader('Content-Type', 'application/json; charset=UTF-8');
      x.send(JSON.stringify(arr || []));
      return true;
    } catch (e) { _fileOK = false; return false; }
  }

  function syncGlobal() { try { global.PRODUCTION_DATA = _data; } catch (e) {} return _data; }
  function emitReady(src) { _listeners.forEach(function (fn) { try { fn(src); } catch (e) {} }); }
  function onFileReady(fn) { if (typeof fn === 'function') _listeners.push(fn); }

  function setData(arr, src) {
    var list = Array.isArray(arr) ? arr : [];
    _data = list.map(normalize);
    syncGlobal();
    lsSet(STORE_KEY, _data);
    emitReady(src || 'file');
  }

  function init() {
    var factory = captureFactory();
    var curSig = sigOf(factory);
    var saved = lsGet(STORE_KEY);
    // 先用 localStorage/出厂数据秒开，保证按钮立刻可用
    var snap = lsGet(FACTORY_KEY);
    if (!snap || sigOf(snap) !== curSig) lsSet(FACTORY_KEY, factory);
    var ss = lsGet(SIG_KEY);
    if (ss && ss !== curSig) saved = null;
    if (!ss && lsGet(CLEAR_KEY) && !saved) { _data = []; syncGlobal(); emitReady('clear'); fileSave([]); return; }
    _data = (saved && saved.length) ? saved.map(normalize) : factory.map(normalize);
    syncGlobal();
    lsSet(SIG_KEY, curSig);
    lsRemove(CLEAR_KEY);
    emitReady('ls');
    // 异步拉文件，到了再覆盖一次并通知页面刷新
    fileLoadAsync(function (fd) {
      if (fd && fd.length) setData(fd, 'file');
      else if (fd && fd.length === 0) { _data = []; syncGlobal(); lsRemove(CLEAR_KEY); emitReady('file-empty'); }
      else fileSave(_data);
    });
  }

  function getData() { return _data.map(function (r) { return normalize(r); }); }
  function addRecord(rec) { _data.push(normalize(rec)); syncGlobal(); persist(); return _data.length - 1; }
  function updateRecord(idx, rec) { if (idx < 0 || idx >= _data.length) return false; _data[idx] = normalize(rec); syncGlobal(); persist(); return true; }
  function deleteRecord(idx) { if (idx < 0 || idx >= _data.length) return false; _data.splice(idx, 1); syncGlobal(); persist(); return true; }
  function persist() { fileSave(_data); return lsSet(STORE_KEY, _data); }
  function resetToFactory() { var f = captureFactory(); lsSet(FACTORY_KEY, f); lsSet(SIG_KEY, sigOf(f)); _data = f.map(normalize); syncGlobal(); persist(); return _data.length; }
  function clearAll() { _data = []; syncGlobal(); lsRemove(STORE_KEY); lsRemove(SIG_KEY); lsSet(CLEAR_KEY, '1'); persist(); return 0; }
  function factoryCount() { return captureFactory().length; }

  function stringifyRecord(r, indent) {
    var pad = indent || '', parts = [];
    for (var i = 0; i < FIELDS.length; i++) {
      var k = FIELDS[i], v = r[k], vs;
      if (v === null || v === undefined || v === '') vs = (NUM_FIELDS.indexOf(k) >= 0) ? 'null' : "''";
      else if (typeof v === 'number') vs = String(v);
      else vs = "'" + String(v).replace(/'/g, "\\'") + "'";
      parts.push(pad + '  ' + k + ': ' + vs);
    }
    return pad + '{ ' + parts.join(', ') + ' }';
  }
  function exportJS() {
    var body = _data.map(function (r) { return stringifyRecord(r, '  '); }).join(',\n');
    var now = new Date(), t = now.getFullYear() + '-' + String(now.getMonth()+1).padStart(2,'0') + '-' + String(now.getDate()).padStart(2,'0');
    return '/* exported */\nconst PRODUCTION_DATA = [\n' + body + '\n\n];\n';
  }
  function exportJSON() { return JSON.stringify(_data, null, 2); }
  function parseImport(text) {
    if (!text || !String(text).trim()) throw new Error('文件内容为空');
    var s = String(text).trim().replace(/^\uFEFF/, '').replace(/^```[a-zA-Z]*\s*/, '').replace(/```\s*$/, '').trim();
    var arr = null;
    function extractArray(t) {
      var st = t.indexOf('['); if (st < 0) return null;
      var d = 0, q = null, esc = false, lineC = false, blockC = false;
      for (var i = st; i < t.length; i++) {
        var c = t[i], nxt = t[i+1];
        if (lineC) { if (c === '\n') lineC = false; continue; }
        if (blockC) { if (c === '*' && nxt === '/') { blockC = false; i++; } continue; }
        if (q) { if (esc) esc = false; else if (c === '\\') esc = true; else if (c === q) q = null; continue; }
        if (c === '/' && nxt === '/') { lineC = true; i++; continue; }
        if (c === '/' && nxt === '*') { blockC = true; i++; continue; }
        if (c === '"' || c === "'" || c === '`') { q = c; continue; }
        if (c === '[') d++; else if (c === ']') { d--; if (d === 0) return t.slice(st, i+1); }
      }
      return null;
    }
    var noComment = s.replace(/^\s*\/\/.*$/gm, '').trim();
    if (noComment.charAt(0) === '[') { try { arr = JSON.parse(noComment); } catch (e) {} }
    if (!arr) {
      var m = extractArray(s);
      if (s.charAt(0) !== '[' && !/(?:const|let|var)?\s*PRODUCTION_DATA\s*=/m.test(s)) m = null;
      if (!m && s.charAt(0) === '[') m = s;
      if (m) {
        var cand = m.replace(/\/\*[\s\S]*?\*\//g, '').replace(/^\s*\/\/.*$/gm, '').replace(/,\s*([}\]])/g, '$1').replace(/'/g, '"');
        try { arr = JSON.parse(cand); } catch (e2) {}
      }
    }
    if (!Array.isArray(arr)) throw new Error('未能解析出记录数组');
    var rows = [], bad = 0;
    for (var j = 0; j < arr.length; j++) {
      var nr = normalize(arr[j]);
      if ((nr.日期 === '' || nr.日期 === null) && (nr.班组 === '' || nr.班组 === null)) { bad++; continue; }
      rows.push(nr);
    }
    return { rows: rows, skipped: bad, total: arr.length };
  }
  function mergeRecords(rows) {
    var map = {}, order = [], added = 0, updated = 0;
    _data.forEach(function (r) { var k = r.日期 + '|' + r.班组; if (!map[k]) { map[k] = []; order.push(k); } map[k].push(r); });
    rows.forEach(function (nr) {
      var k = nr.日期 + '|' + nr.班组;
      if (map[k] && map[k].length) { map[k][0] = normalize(nr); updated++; }
      else { map[k] = [normalize(nr)]; order.push(k); added++; }
    });
    _data = []; order.forEach(function (k) { _data = _data.concat(map[k]); });
    syncGlobal(); persist(); return { added: added, updated: updated };
  }
  function importText(text, mode) {
    var res = parseImport(text);
    if (mode === 'merge') { var m = mergeRecords(res.rows); return { mode: 'merge', added: m.added, updated: m.updated, skipped: res.skipped, total: _data.length }; }
    _data = res.rows.slice(); syncGlobal(); persist(); return { mode: 'replace', added: _data.length, updated: 0, skipped: res.skipped, total: _data.length };
  }
  function stats() { var t = {}; _data.forEach(function (r) { t[r.班组] = (t[r.班组] || 0) + 1; }); return { total: _data.length, teams: t }; }

  var api = {
    getData: getData, addRecord: addRecord, updateRecord: updateRecord, deleteRecord: deleteRecord,
    persist: persist, resetToFactory: resetToFactory, clearAll: clearAll, clearAllData: clearAll,
    factoryCount: factoryCount, exportJS: exportJS, exportJSON: exportJSON,
    parseImport: parseImport, importText: importText, stats: stats,
    onFileReady: onFileReady, FIELDS: FIELDS, NUM_FIELDS: NUM_FIELDS
  };
  global.DataBridge = api;
  init();
})(window);
