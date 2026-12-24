// Private copy of the Breathe backend with sample data. In memory only: stopping it erases everything.
const API = process.env.USERPROFILE + '/Documents/GitHub/Breathe/api';
const req = (m) => require(require.resolve(m, { paths: [API] }));
(async () => {
  const { MongoMemoryServer } = req('mongodb-memory-server');
  const mongod = await MongoMemoryServer.create();
  Object.assign(process.env, {
    MONGO_URI: mongod.getUri(), JWT_SECRET: 'local-only', GLOBAL_RATE_MAX: '100000',
    LOGIN_RATE_MAX: '1000', REGISTER_RATE_MAX: '1000',
  });
  process.chdir(API);
  // No real mail here: reset letters are printed to the console instead (code + link)
  process.env.RESEND_API_KEY = process.env.RESEND_API_KEY || 'local-print-only';
  const mail = req(API + '/services/emailService');
  mail.sendPasswordReset = async (to, m) => console.log(`[mail] reset code for ${to}: ${m.code} (${m.language}) ${m.link}`);
  mail.sendGoogleAccountNotice = async (to) => console.log(`[mail] ${to} signs in with Google`);
  mail.sendWelcome = async (to) => console.log(`[mail] welcome to ${to}`);
  const app = req(API + '/app');
  const mongoose = req('mongoose');
  await mongoose.connect(process.env.MONGO_URI);
  const M = (n) => req(API + '/models/' + n);
  const [User, Session, Post, Comment, Pin, Challenge] = ['User', 'Session', 'Post', 'Comment', 'GlobePin', 'Challenge'].map(M);
  await Challenge.seedAll();
  const names = ['Alex', 'Sara', 'Kai', 'Maya', 'Leo', 'Nina', 'Omar', 'Yuki', 'Ivan', 'Lucía', 'Noah', 'Priya'];
  const users = [];
  for (const [i, name] of names.entries()) users.push(await User.create({ email: `sample${i}@example.com`, name, password: 'sample-pass-1' }));
  const day = 86400000, now = Date.now(), sessions = [];
  users.forEach((u, i) => {
    for (let d = 0; d < 40; d++) {
      if (d > 2 + i * 2 && (d * 7 + i * 3) % 5 < 2) continue;
      sessions.push({ userId: u._id, sessionDate: new Date(now - d * day - (i + 1) * 1800000), sessionLength: 3 + ((d * 5 + i * 7) % 15), cycles: 6 + d % 9, moodBefore: 4, moodAfter: 5 + d % 4 });
    }
  });
  await Session.insertMany(sessions);
  const cats = ['experience', 'question', 'achievement', 'tip'];
  const texts = ['Box breathing before bed really helps me fall asleep.', 'How long until 4-7-8 feels natural?', '21 days in a row! Small steps work.',
    'Try coherent breathing on the bus, nobody notices.', 'I don&#x27;t skip mornings anymore &amp; I feel calmer.'];
  for (let i = 0; i < 45; i++) {
    const p = await Post.create({ author: users[i % 12]._id, text: texts[i % 5], category: cats[i % 4], tags: ['breathing', cats[i % 4]], likes: users.slice(0, i % 7).map(u => u._id) });
    if (i % 3 === 0) await Comment.create({ post: p._id, author: users[(i + 5) % 12]._id, text: 'Same here, thank you for sharing!' });
  }
  const cities = [['Vancouver', 'Canada', 49.28, -123.12], ['Toronto', 'Canada', 43.65, -79.38], ['Tokyo', 'Japan', 35.68, 139.69], ['Lisbon', 'Portugal', 38.72, -9.14],
    ['Kyiv', 'Ukraine', 50.45, 30.52], ['Madrid', 'Spain', 40.42, -3.7], ['Cape Town', 'South Africa', -33.92, 18.42], ['Lima', 'Peru', -12.05, -77.04]];
  const tech = ['box', '4-7-8', 'wim-hof', 'coherent', 'belly', 'alternate'];
  for (let i = 0; i < 60; i++) {
    const [city, country, lat, lng] = cities[i % 8];
    await Pin.create({ userId: users[i % 12]._id, username: names[i % 12], lat: lat + (i % 5) / 50, lng: lng + (i % 7) / 50, city, country, technique: tech[i % 6], note: 'A quiet place to breathe.', likeCount: i % 9 });
  }
  // The QA account the phone is signed in to: same id, so its saved login keeps working
  const fs = require('fs');
  const backup = process.env.QA_BACKUP || (__dirname + '/qa-backup.json');   // optional: QA account to restore
  if (fs.existsSync(backup)) {
    const props = fs.readFileSync(process.env.USERPROFILE + '/Documents/GitHub/AndroidStudioProjects/Breathe/local.properties', 'utf8');
    const prop = (k) => (props.match(new RegExp('^' + k + '=(.*)$', 'm')) || [])[1]?.trim();
    const { user, sessions: qaSessions } = JSON.parse(fs.readFileSync(backup, 'utf8'));
    await User.create({ _id: user.id, email: user.email, name: user.name, password: prop('QA_TEST_PASSWORD') });
    await Session.insertMany(qaSessions.map(({ __v, ...s }) => s));
    const Integration = M('Integration');
    for (const i of JSON.parse(fs.readFileSync(backup, 'utf8')).integrations ?? []) {
      await Integration.create({ userId: user.id, provider: i.provider, accessToken: 'restored', lastSyncAt: i.lastSyncAt, data: i.data });
    }
    console.log('QA account restored with', qaSessions.length, 'sessions');
  }
  // Premium on this copy: the purchase token "test-token" counts as bought (there is no Google here),
  // and two local-only switches for trying the screens:
  //   curl -X POST "localhost:5000/_local/premium?email=a@b.c&on=1"
  //   curl -X POST "localhost:5000/_local/coach-used?email=a@b.c&count=5"
  const gp = req(API + '/services/googlePlay');
  gp.getProductPurchase = async (productId, token) =>
    token === 'test-token' ? { purchaseState: 0, acknowledgementState: 1, orderId: 'LOCAL' } : { purchaseState: 1, acknowledgementState: 0, orderId: null };
  gp.acknowledge = async () => {};
  const express = req('express');
  const outer = express();
  const byEmail = (q) => User.findOne({ email: String(q.email || '').toLowerCase() });
  outer.post('/_local/premium', async (q, res) => {
    const u = await byEmail(q.query); if (!u) return res.status(404).send('no such user');
    u.premium = q.query.on === '1' ? { active: true, since: new Date(), source: 'local' } : { active: false };
    await u.save(); res.send(`premium ${u.premium.active} for ${u.email}\n`);
  });
  outer.post('/_local/coach-used', async (q, res) => {
    const u = await byEmail(q.query); if (!u) return res.status(404).send('no such user');
    const midnight = new Date(); midnight.setHours(24, 0, 0, 0);
    await mongoose.model('RateLimit').findOneAndUpdate({ key: `coach:user:${u._id}` }, { count: +q.query.count || 0, resetAt: midnight }, { upsert: true });
    res.send(`coach used ${+q.query.count || 0} for ${u.email}\n`);
  });
  outer.use(app);
  outer.listen(5000, '127.0.0.1', () => console.log('READY', { users: users.length, sessions: sessions.length }));
})().catch((e) => { console.error(e); process.exit(1); });
