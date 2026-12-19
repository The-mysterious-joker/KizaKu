@file:Suppress("unused", "UNUSED_PARAMETER")

package eu.kanade.tachiyomi.network

import android.content.Context
import com.dokar.quickjs.quickJs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class JavaScriptEngine(context: Context) {
    @Suppress("UNCHECKED_CAST")
    suspend fun <T> evaluate(script: String): T = withContext(Dispatchers.Default) {
        val result: Any? = quickJs {
            evaluate<Any?>(BROWSER_POLYFILL_JS + "\n" + script)
        }
        result as T
    }

    companion object {
        private val BROWSER_POLYFILL_JS = """
            (function(g) {
              if (typeof g.globalThis === 'undefined') g.globalThis = g;
              if (typeof g.window === 'undefined') g.window = g;
              if (typeof g.self === 'undefined') g.self = g;
              if (typeof g.console === 'undefined') {
                g.console = {
                  log: function() {},
                  warn: function() {},
                  error: function() {},
                  info: function() {},
                  debug: function() {}
                };
              }
              var chars = 'ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/=';
              if (typeof g.btoa === 'undefined') {
                g.btoa = function(input) {
                  var str = String(input);
                  var output = '';
                  for (var block = 0, charCode, i = 0, map = chars;
                       str.charAt(i | 0) || (map = '=', i % 1);
                       output += map.charAt(63 & block >> 8 - i % 1 * 8)) {
                    charCode = str.charCodeAt(i += 3 / 4);
                    if (charCode > 0xFF) {
                      throw new Error('btoa failed: character out of Latin1 range');
                    }
                    block = block << 8 | charCode;
                  }
                  return output;
                };
              }
              if (typeof g.atob === 'undefined') {
                g.atob = function(input) {
                  var str = String(input).replace(/=+$/, '');
                  var output = '';
                  if (str.length % 4 === 1) {
                    throw new Error('atob failed: invalid base64 string');
                  }
                  for (var bc = 0, bs = 0, buffer, i = 0;
                       (buffer = str.charAt(i++));
                       ~buffer && (bs = bc % 4 ? bs * 64 + buffer : buffer, bc++ % 4)
                         ? output += String.fromCharCode(255 & bs >> (-2 * bc & 6))
                         : 0) {
                    buffer = chars.indexOf(buffer);
                  }
                  return output;
                };
              }
              if (typeof g.TextEncoder === 'undefined') {
                g.TextEncoder = function TextEncoder() {};
                g.TextEncoder.prototype.encode = function(str) {
                  var s = unescape(encodeURIComponent(String(str)));
                  var arr = new Uint8Array(s.length);
                  for (var i = 0; i < s.length; i++) arr[i] = s.charCodeAt(i);
                  return arr;
                };
              }
              if (typeof g.TextDecoder === 'undefined') {
                g.TextDecoder = function TextDecoder() {};
                g.TextDecoder.prototype.decode = function(bytes) {
                  if (!bytes) return '';
                  var arr = bytes instanceof Uint8Array ? bytes : new Uint8Array(bytes);
                  var s = '';
                  for (var i = 0; i < arr.length; i++) s += String.fromCharCode(arr[i]);
                  try { return decodeURIComponent(escape(s)); } catch (e) { return s; }
                };
              }
            })(typeof globalThis !== 'undefined' ? globalThis : this);
        """.trimIndent()
    }
}
