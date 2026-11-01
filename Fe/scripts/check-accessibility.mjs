import { readdirSync, readFileSync } from 'node:fs'
import { join, relative } from 'node:path'

const sourceRoot = join(process.cwd(), 'src')
const violations = []

function lineOf(source, index) {
  return source.slice(0, index).split('\n').length
}

function walk(directory) {
  for (const entry of readdirSync(directory, { withFileTypes: true })) {
    const path = join(directory, entry.name)
    if (entry.isDirectory()) walk(path)
    if (!entry.isFile() || !path.endsWith('.vue')) continue
    const source = readFileSync(path, 'utf8')

    for (const match of source.matchAll(/<img\b[^>]*>/gi)) {
      if (!/\b:?(alt)\s*=/.test(match[0])) {
        violations.push(`${relative(process.cwd(), path)}:${lineOf(source, match.index)} image is missing alt text`)
      }
    }

    for (const match of source.matchAll(/<a\b[^>]*target=["']_blank["'][^>]*>/gi)) {
      if (!/\brel=["'][^"']*noopener/.test(match[0])) {
        violations.push(`${relative(process.cwd(), path)}:${lineOf(source, match.index)} external tab is missing rel="noopener"`)
      }
    }
  }
}

walk(sourceRoot)
if (violations.length) {
  console.error(violations.join('\n'))
  process.exit(1)
}
console.log('Accessibility static guard passed: image alternatives and external-tab safety are present.')
