import { readFile } from 'node:fs/promises'
import { test } from 'node:test'
import { assertFails as deny, assertSucceeds as allow, initializeTestEnvironment } from '@firebase/rules-unit-testing'

if (!/^127\.0\.0\.1:\d+$/.test(process.env.FIREBASE_DATABASE_EMULATOR_HOST ?? '')) throw Error('Solo emulador')
test('Vinculación privada y permisos de TV', { timeout: 30000 }, async t => {
  const rules = await readFile(new URL('database.rules.json', import.meta.url), 'utf8')
  const env = await initializeTestEnvironment({ projectId:'demo-fabringo', database:{rules} })
  t.after(() => env.cleanup())
  await env.clearDatabase()
  const [tv, host, other] = ['tv','host','other'].map(id => env.authenticatedContext(id).database())
  const guest = env.unauthenticatedContext().database()
  const key = 'tv1/ABCD2345'
  const room = { created:{'.sv':'timestamp'}, display:'tv' }
  const state = { rev:1, time:room.created, called:'0475', music:20, urn:true, filtered:false, pattern:'Full', event:'sync', voice:'male' }
  const seed = value => env.withSecurityRulesDisabled(c => c.database().ref(key).set(value))
  for(const bad of ['ABCD234','ABCD23456','ABCD01OI'])await deny(tv.ref('tv1/'+bad).set(room))
  await deny(guest.ref(key).set(room))
  await deny(tv.ref(key).set({...room,host:'host'}))
  await deny(tv.ref(key).set({...room,created:Date.now()+30000}))
  await deny(tv.ref(key).set({...room,activeAt:room.created}))
  await allow(tv.ref(key).set(room))
  await deny(tv.ref(key+'/activeAt').set(room.created))
  await allow(tv.ref(key).onDisconnect().remove())
  await deny(tv.ref(key+'/host').set('tv'))
  await deny(other.ref(key+'/host').set('host'))
  await deny(host.ref(key).once('value'))
  await allow(host.ref(key+'/host').set('host'))
  await deny(other.ref(key+'/host').set('other'))
  for (const db of [tv,host,guest,other]) {
    await deny(db.ref('/').once('value'))
    await deny(db.ref('tv1').once('value'))
    await deny(db.ref(key+'/created').set(room.created))
    await deny(db.ref(key+'/display').set('other'))
  }
  await allow(host.ref(key).onDisconnect().remove())
  await allow(host.ref(key+'/state').set(state))
  await allow(tv.ref(key+'/state').once('value'))
  await allow(tv.ref(key+'/ack').set(1))
  await allow(host.ref(key+'/ack').once('value'))
  await deny(host.ref(key+'/ack').set(1))
  await deny(tv.ref(key+'/ack').set(2))
  for (const db of [guest,other]) {
    await deny(db.ref(key+'/state').once('value'))
    await deny(db.ref(key).remove())
    await deny(db.ref(key+'/state').set({...state,rev:2}))
  }
  await deny(tv.ref(key+'/state').set({...state,rev:2}))
  for (const bad of [{rev:1},{called:'76'},{event:'unknown'},{music:101},{private:true}]) {
    await deny(host.ref(key+'/state').set({...state,rev:2,...bad}))
  }
  const card='02203148610321324962102300506311274159721230456075'
  const review={...state,rev:2,event:'more',card}
  for(const bad of [{event:'sync'},{card:card.slice(2)},{card:'00'+card.slice(2)},{card:'76'+card.slice(2)}]){
    await deny(host.ref(key+'/state').set({...review,...bad}))
  }
  await deny(tv.ref(key+'/state').set(review))
  await allow(host.ref(key+'/state').set(review))
  await allow(tv.ref(key+'/state/card').once('value'))
  await allow(host.ref(key+'/state').set({...state,rev:3,event:'waiting',called:''}))
  await deny(other.ref(key+'/host').set('other'))
  await allow(host.ref(key+'/state').set({...state,rev:4,called:'',pattern:'X'}))
  await allow(host.ref(key).remove())
  await deny(tv.ref(key).once('value'))
  await seed({...room,created:Date.now()-301000})
  await deny(host.ref(key+'/host').set('host'))
  const longGame={...room,created:Date.now()-8*3600000,host:'host'}
  const recent={...state,time:Date.now()-29*60000}
  await seed({...longGame,state:recent})
  await allow(host.ref(key).once('value'))
  await deny(host.ref(key+'/activeAt').set(room.created))
  await deny(other.ref(key+'/activeAt').set(room.created))
  await deny(tv.ref(key+'/activeAt').set(Date.now()+60000))
  await allow(tv.ref(key+'/activeAt').set(room.created))
  const silent={...longGame,state:{...state,time:Date.now()-31*60000}}
  await seed({...silent,activeAt:Date.now()-60000})
  await allow(host.ref(key+'/state').set({...state,rev:2}))
  await seed({...silent,activeAt:Date.now()-31*60000})
  await deny(tv.ref(key+'/activeAt').set(room.created))
  await deny(tv.ref(key+'/ack').set(1))
  await deny(host.ref(key+'/state').set({...state,rev:2}))
  await deny(host.ref(key).once('value'))
  await allow(tv.ref(key).remove())
  await seed(longGame)
  await deny(host.ref(key+'/state').set(state))
  await deny(tv.ref(key+'/state').once('value'))
})
