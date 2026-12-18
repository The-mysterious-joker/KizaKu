// SPDX-License-Identifier: GPL-3.0-or-later
package org.json

/**
 * Drop-in runtime subclass of Android's system [JSONObject] for `.hiki` DEX plugins that were
 * compiled against a non-standard `org.json.JSONObject.put(Object, String): Unit` helper.
 *
 * Byte-length & lexicographical DEX invariant:
 *   `"Lorg/json/JSONObject;"` -> `"Lorg/json/JSONObjecu;"`
 *   Both descriptors are exactly 21 MUTF-8 bytes, and `'u'` > `'t'` keeps DEX `string_ids`
 *   strictly sorted without shifting any offsets inside the `.hiki` DEX payload.
 */
open class JSONObjecu : JSONObject {

    constructor() : super()

    constructor(json: String) : super(json)

    constructor(copyFrom: Map<*, *>) : super(copyFrom)

    constructor(source: JSONObject) : super() {
        val it = source.keys()
        while (it.hasNext()) {
            val k = it.next()
            val v = source.opt(k)
            val mapped = if (v is JSONObject && v !is JSONObjecu) JSONObjecu(v) else v
            super.put(k, mapped)
        }
    }

    open fun put(key: Any?, value: String?) {
        val normalizedKey = key?.toString() ?: return
        super.put(normalizedKey, value)
    }

    open fun put(key: Any?, value: Any?) {
        val normalizedKey = key?.toString() ?: return
        val mapped = if (value is JSONObject && value !is JSONObjecu) JSONObjecu(value) else value
        super.put(normalizedKey, mapped)
    }

    override fun optJSONObject(name: String): JSONObjecu? {
        val raw = super.optJSONObject(name) ?: return null
        return raw as? JSONObjecu ?: JSONObjecu(raw)
    }

    override fun getJSONObject(name: String): JSONObjecu {
        val raw = super.getJSONObject(name)
        return raw as? JSONObjecu ?: JSONObjecu(raw)
    }

    companion object {
        fun wrap(source: JSONObject?): JSONObjecu? = when (source) {
            null -> null
            is JSONObjecu -> source
            else -> JSONObjecu(source)
        }
    }
}
