// © 2026 hayferdahmer. All rights reserved. RASKOL Proprietary License v2.0, see LICENSE.
// SPDX-License-Identifier: LicenseRef-Raskol-Proprietary-2.0
const mc = require('minecraft-protocol');

const client = mc.createClient({
  host: '127.0.0.1',
  port: 25576,
  username: 'RaskolLP01QA',
  auth: 'offline',
  version: '26.2'
});

client.on('login', () => console.log('LP-01 protocol client joined Paper 26.2'));
client.on('end', reason => console.log('LP-01 protocol client ended:', reason || 'closed'));
client.on('error', error => {
  console.error('LP-01 protocol client error:', error);
  process.exitCode = 1;
});
