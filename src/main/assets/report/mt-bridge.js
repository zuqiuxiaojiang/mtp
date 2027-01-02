/* mt-bridge.js —— MT 插件内置浏览器适配（在原网页 bridge.js 之后加载）
 * 1. 用 MTBridge（若有）持久化数据，避免 file:// 下 localStorage 被清空/隔离
 * 2. 导出走剪贴板（内置浏览器没有 APK 的保存/分享接口）
 * 3. 导入可读取 MT 管理器选中的文件文本（若宿主提供 MTBridge.pickFile）
 */
(function () {
  'use strict';
  var B = window.DataBridge;
  var MT = window.MTBridge || null;

  function lsSet(k, v) { try { localStorage.setItem(k, v); } catch (e) {} }
  function lsGet(k) { try { return localStorage.getItem(k); } catch (e) { return null; } }

  if (B && MT && MT.load) {
    var raw = null;
    try { raw = MT.load(); } catch (e) {}
    if (raw && String(raw).trim()) {
      try { B.importText(String(raw), 'replace'); } catch (e) {}
    }
    var _persist = B.persist;
    B.persist = function () {
      var r = _persist.apply(this, arguments);
      try { MT.save(B.exportJSON()); } catch (e) {}
      return r;
    };
    window.addEventListener('beforeunload', function () {
      try { MT.save(B.exportJSON()); } catch (e) {}
    });
    if (lsGet('production_data_v1') === null && raw && String(raw).trim()) {
      B.persist();
    }
  }

  // 导出：优先原生保存，其次剪贴板
  window.__mtSave = function (filename, text) {
    if (MT && MT.saveAs) { try { if (MT.saveAs(filename, text)) return true; } catch (e) {} }
    if (MT && MT.copy) { try { MT.copy(text); return true; } catch (e) {} }
    if (navigator.clipboard && navigator.clipboard.writeText) {
      try { navigator.clipboard.writeText(text); return true; } catch (e) {}
    }
    return false;
  };

  // 导入：若宿主提供选文件，把结果交给页面导入框
  window.__mtPick = function (cb) {
    if (MT && MT.pickFile) { try { MT.pickFile(cb); return true; } catch (e) {} }
    return false;
  };
})();
