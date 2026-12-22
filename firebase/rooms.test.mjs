import { readFile } from 'node:fs/promises'
import { test } from 'node:test'
import { assertFails, assertSucceeds, initializeTestEnvironment } from '@firebase/rules-unit-testing'

const projectId = 'demo-fabringo'
const endpoint = process.env.FIREBASE_DATABASE_EMULATOR_HOST
if (!/^127\.0\.0\.1:\d+$/.test(endpoint ?? '')) throw Error('Se requiere el emulador local')

for (const file of ['database.rules.json', 'rooms.rules.json']) {
  test(file, { timeout: 30000 }, async t => {
    const rules = await readFile(new URL(file, import.meta.url), 'utf8')
    const env = await initializeTestEnvironment({ projectId, database: { rules } })
    t.after(() => env.cleanup())
    await env.clearDatabase()
    const room = 'rooms/demo'
    const path = room + '/state'
    const first = { revision: 1, phase: 'ready', called: '' }
    const next = { revision: 2, phase: 'revealed', called: '0575' }
    const host = env.authenticatedContext('host').database()
    const tv = env.authenticatedContext('screen').database()
    const other = env.authenticatedContext('other').database()
    const guest = env.unauthenticatedContext().database()
    const adminSet = (key, value) =>
      env.withSecurityRulesDisabled(ctx => ctx.database().ref(key).set(value))
    await adminSet(room, {
      hostUid: 'host', expiresAt: Date.now() + 60000, displays: { screen: true }
    })
    for (const db of [guest, other, tv, host]) {
      for (const key of ['/', 'rooms', room, room + '/displays', 'codes']) {
        await assertFails(db.ref(key).once('value'))
      }
      await assertFails(db.ref('rooms/new').set({ hostUid: 'host' }))
      await assertFails(db.ref(room + '/displays/other').set(true))
      await assertFails(db.ref(room + '/hostUid').set('other'))
      await assertFails(db.ref(room + '/expiresAt').set(Date.now() + 90000))
    }
    if (file === 'database.rules.json') {
      for (const db of [guest, other, tv, host]) {
        await assertFails(db.ref(path).set(first))
        await assertFails(db.ref(path).once('value'))
      }
      return
    }
    await assertSucceeds(host.ref(path).set(first))
    for (const db of [guest, other]) {
      await assertFails(db.ref(path).once('value'))
      await assertFails(db.ref(path).set(next))
    }
    await assertSucceeds(host.ref(path).once('value'))
    await assertSucceeds(tv.ref(path).once('value'))
    await assertFails(tv.ref(path).set(next))
    await assertFails(host.ref(path).remove())
    await assertFails(host.ref(path + '/phase').set('paused'))
    for (const invalid of [{ revision: 1 }, { unknown: true }, { called: '76' }, { phase: 'bad' }]) {
      await assertFails(host.ref(path).set({ ...next, ...invalid }))
    }
    await assertSucceeds(host.ref(path).set(next))
    await adminSet(room + '/displays/screen', null)
    await assertFails(tv.ref(path).once('value'))
    await adminSet(room + '/expiresAt', 1)
    await assertFails(host.ref(path).once('value'))
    await assertFails(host.ref(path).set({ ...next, revision: 3 }))
  })
}
