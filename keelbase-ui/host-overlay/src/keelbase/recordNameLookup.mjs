// SPDX-License-Identifier: Apache-2.0

// Record names asked for by opening a row — asked **once per reference**, and asked again when the
// windows that say *which* reference the row is about arrive after the row itself did.
//
// BL-144 (2026-12-27): the audit rows render before the write ledger and the confirmation queue — measured
// about 0.4–0.6 s earlier. `onExpand` used to compose the reference only at the moment of the click, so an
// early expand found neither, asked nothing, and was never run again: the third question stayed 「未记录」
// for good, and no `record-names` request was ever sent. Keeping the open rows here gives the page one
// place to replay them when the windows land; the answer cache and the in-flight map keep that replay from
// turning into a second request for the same reference.
//
// 读者摊开一行才去问的记录名 —— **每个引用只问一次**；而「这一行说的是哪个引用」所依赖的那两扇窗晚于
// 行本身到达时，再问一次。
//
// BL-144（2026-12-27）：审计行先于写入台账与确认队列渲染 —— 实测早 0.4–0.6 秒。`onExpand` 原先只在点击
// 那一刻组合引用，早展开时两者都还没有，便不问、也不会再被跑一次：第三问于是永远「未记录」，`record-names`
// 请求一次都没发过。把已展开的行记在这里，页面就有了一处在两窗落地时重放它们的地方；答案缓存与在途表
// 保证这次重放不会对同一个引用变成第二次请求。

/**
 * @param {object} options
 * @param {(type: string | null | undefined, id: string | number) => Promise<string>} options.resolveName
 *   Asks the host; never rejects (a name it cannot give comes back as `''`).
 * @param {(names: Record<string, string>) => void} [options.onChange]
 *   Called with a fresh snapshot after every answer, so a reactive holder can replace its object.
 */
export function createRecordNameLookup({ resolveName, onChange } = {}) {
  /** `type#id` → masked name. An empty string is a real answer: the host could not name that record. */
  /** `type#id` → 掩码后的名字。空串是**一个答案**：宿主给不出这个名字。 */
  const names = {}
  /** `type#id` → the request already on the wire, so a replay during it asks nothing new. */
  /** `type#id` → 已经在途的请求，故在途期间的重放不再发新的。 */
  const inflight = new Map()
  /** Row ids the reader currently has open. / 读者当前摊开的行 id。 */
  const expanded = new Set()

  const keyOf = (type, id) => `${type ?? ''}#${id}`

  function publish() {
    if (onChange) onChange({ ...names })
  }

  async function ask(type, id) {
    if (id === null || id === undefined) return ''
    const key = keyOf(type, id)
    if (Object.prototype.hasOwnProperty.call(names, key)) return names[key]
    let pending = inflight.get(key)
    if (!pending) {
      pending = Promise.resolve(resolveName(type, id)).then((name) => {
        names[key] = name ?? ''
        inflight.delete(key)
        publish()
        return names[key]
      })
      inflight.set(key, pending)
    }
    return pending
  }

  /** The answer already held, or `undefined` if this reference was never asked. */
  /** 已经拿到的答案；没问过这个引用就是 `undefined`。 */
  function nameOf(type, id) {
    return names[keyOf(type, id)]
  }

  /** Record an answer obtained elsewhere (a batch read), so a replay does not ask for it again. */
  /** 记下一份从别处（批量读）拿到的答案，重放时不再为它发请求。 */
  function merge(table) {
    let changed = false
    for (const [key, name] of Object.entries(table || {})) {
      if (!Object.prototype.hasOwnProperty.call(names, key)) {
        names[key] = name ?? ''
        changed = true
      }
    }
    if (changed) publish()
  }

  /** The reader opened this row / closed this row. */
  /** 读者摊开了这一行 / 收起了这一行。 */
  function open(rowId) {
    expanded.add(rowId)
  }
  function close(rowId) {
    expanded.delete(rowId)
  }
  function reset() {
    expanded.clear()
  }

  /** Take the table's own list of open rows, so a collapse is forgotten and an open is remembered. */
  /** 按表格给出的「摊开着的那几行」对齐：收起的忘掉、摊开的记住。 */
  function sync(rowIds) {
    const next = new Set(rowIds || [])
    for (const rowId of [...expanded]) {
      if (!next.has(rowId)) expanded.delete(rowId)
    }
    for (const rowId of next) expanded.add(rowId)
  }

  /**
   * Ask for the reference the row composes **right now**. An early expand gets `null` from `refOf` and
   * asks nothing — that is the point; the replay below is what picks it up once the windows are here.
   *
   * 按这一行**此刻**组合出的引用去问。早展开时 `refOf` 回 `null`，于是什么都不问 —— 这正是它该做的；
   * 两窗到齐之后由下面的重放把它拾起来。
   */
  async function resolveRow(row, refOf) {
    const ref = refOf(row)
    if (!ref) return ''
    return ask(ref.resultType, ref.resultId)
  }

  /**
   * Replay every row still open — called when the ledger or the confirmation queue lands. A row that
   * already got its name costs nothing (cache); a request still on the wire costs nothing either
   * (in-flight map). Rows opened after this replay ask on their own, as they should.
   *
   * 重放每一行仍然摊开的行 —— 台账或确认队列落地时调用。已经拿到名字的行不花请求（缓存）；请求仍在途的
   * 也不花（在途表）。在这次重放之后才摊开的行会自己问，本来也该如此。
   */
  async function replay({ rowOf, refOf }) {
    for (const rowId of [...expanded]) {
      const row = rowOf(rowId)
      if (!row) continue
      await resolveRow(row, refOf)
    }
  }

  return { ask, nameOf, merge, open, close, sync, reset, resolveRow, replay, names, openCount: () => expanded.size }
}
