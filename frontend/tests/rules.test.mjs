// Runs the Java tests of the booking rules (Waseda-SE/test/hrs/BookingRulesTest.java)
import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { rmSync } from 'node:fs'
import { test } from 'node:test'
import { compile, javaArgs } from './server.mjs'

test('B01 to B44 booking rules', () => {
  const classes = compile()
  try {
    const { status, stdout, stderr } = spawnSync('java', ...javaArgs(classes, 'hrs.BookingRulesTest'))
    assert.equal(status, 0, `${stdout}${stderr}`)
  } finally {
    rmSync(classes, { recursive: true, force: true })
  }
})
