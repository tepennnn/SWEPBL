import { execFileSync, spawn } from 'node:child_process'
import { mkdtempSync, readdirSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { delimiter, join } from 'node:path'
import { fileURLToPath } from 'node:url'

const project = fileURLToPath(new URL('../../Waseda-SE', import.meta.url))
const hsqldb = join(project, 'lib', 'hsqldb.jar')

/** Arguments for spawn('java', ...) and spawnSync('java', ...) */
export function javaArgs(classes, main, options = []) {
  return [[...options, '-cp', [classes, hsqldb].join(delimiter), main], { cwd: project, encoding: 'utf8' }]
}

export function compile() {
  const classes = mkdtempSync(join(tmpdir(), 'hrs-test-'))
  const sources = ['src', 'test'].flatMap((folder) =>
    readdirSync(join(project, folder), { recursive: true })
      .filter((file) => file.endsWith('.java'))
      .map((file) => join(folder, file)),
  )
  execFileSync('javac', ['-encoding', 'MS932', '-nowarn', '-d', classes, '-cp', hsqldb, ...sources], { cwd: project, stdio: 'pipe' })
  return classes
}

/** Starts the web server on a new test database in memory; the real mydb is never opened */
export async function startServer(port) {
  const classes = compile()
  const server = spawn('java', ...javaArgs(classes, 'hrs.TestServer', [`-Dhrs.web.port=${port}`]))
  const stop = () => {
    server.kill()
    rmSync(classes, { recursive: true, force: true })
  }
  server.stderr.pipe(process.stderr)
  await new Promise((resolve, reject) => {
    server.stdout.on('data', (text) => String(text).includes('is running on') && resolve())
    server.on('exit', (code) => reject(new Error(`The test server stopped with code ${code}`)))
  }).catch((error) => {
    stop()
    throw error
  })
  return { url: `http://localhost:${port}`, stop }
}
