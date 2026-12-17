// Renders the repo's README.md the way GitHub shows it, once for each colour theme, so that it can
// be looked at before it is pushed. Run it with `just preview`, then open the pages it names.
//
// It uses GitHub's Markdown dialect, GitHub's rules for which HTML is kept, GitHub's code
// highlighter and GitHub's CSS. It is still an imitation: github.com has the last word.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath, pathToFileURL} from 'node:url';
import {unified} from 'unified';
import remarkParse from 'remark-parse';
import remarkGfm from 'remark-gfm';
import remarkRehype from 'remark-rehype';
import rehypeRaw from 'rehype-raw';
import rehypeSanitize, {defaultSchema} from 'rehype-sanitize';
import rehypeStringify from 'rehype-stringify';
import {createStarryNight, common} from '@wooorm/starry-night';
import {visit} from 'unist-util-visit';
import {toString} from 'hast-util-to-string';
import {remarkAlert} from 'remark-github-blockquote-alert';

const here = path.dirname(fileURLToPath(import.meta.url));
const repo = path.resolve(here, '../..');
const out = path.join(repo, 'build/readme-preview');
const markdown = fs.readFileSync(path.join(repo, 'README.md'), 'utf8');
const starryNight = await createStarryNight(common);

// GitHub wraps a code block in a div named for its language and colours the code.
function highlight() {
  return (tree) => {
    visit(tree, 'element', (node, index, parent) => {
      if (node.tagName !== 'pre' || !parent) return;
      const code = node.children.find((child) => child.tagName === 'code');
      if (!code) return;
      const name = (code.properties.className || []).find((name) => String(name).startsWith('language-'));
      const language = name ? String(name).slice('language-'.length) : null;
      const scope = language && starryNight.flagToScope(language);
      if (scope) code.children = starryNight.highlight(toString(code), scope).children;
      parent.children[index] = {
        type: 'element',
        tagName: 'div',
        properties: {className: ['highlight', language ? 'highlight-source-' + language : '']},
        children: [{type: 'element', tagName: 'pre', properties: {}, children: code.children}],
      };
    });
  };
}

// GitHub shows the <source> of a <picture> that matches its own theme, so each page gets that one.
function pickTheme(theme) {
  return (tree) => {
    visit(tree, 'element', (node) => {
      if (node.tagName !== 'picture') return;
      const image = node.children.find((child) => child.tagName === 'img');
      const sources = node.children.filter((child) => child.tagName === 'source');
      const match = sources.find((source) => String(source.properties.media || '').includes('prefers-color-scheme: ' + theme));
      if (image && match) image.properties.src = String(match.properties.srcSet || match.properties.srcset);
      node.children = image ? [image] : [];
    });
  };
}

const allowed = {
  ...defaultSchema,
  // GitHub adds the classes and icons of an alert after it has cleaned the HTML, so keep the plugin's.
  attributes: {
    ...defaultSchema.attributes,
    div: [...(defaultSchema.attributes.div || []), ['className', /^markdown-alert/]],
    p: [...(defaultSchema.attributes.p || []), ['className', /^markdown-alert/]],
    svg: ['className', 'viewBox', 'width', 'height', 'ariaHidden'],
    path: ['d'],
  },
  tagNames: [...defaultSchema.tagNames, 'svg', 'path'],
};

fs.mkdirSync(out, {recursive: true});
for (const theme of ['light', 'dark']) {
  const body = String(
    await unified()
      .use(remarkParse)
      .use(remarkGfm)
      .use(remarkAlert)
      .use(remarkRehype, {allowDangerousHtml: true})
      .use(rehypeRaw)
      .use(rehypeSanitize, allowed)
      .use(pickTheme, theme)
      .use(highlight)
      .use(rehypeStringify)
      .process(markdown),
  );
  const css = fs.readFileSync(path.join(here, `node_modules/github-markdown-css/github-markdown-${theme}.css`), 'utf8');
  const page = theme === 'dark' ? '#0d1117' : '#ffffff';
  const border = theme === 'dark' ? '#3d444d' : '#d1d9e0';
  // The pictures are read from the repo through <base>, so a redrawn picture only needs a reload.
  const html = `<!doctype html><html><head><meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="color-scheme" content="${theme}">
<title>README.md (${theme})</title>
<base href="${pathToFileURL(repo).href}/">
<style>${css}</style>
<style>
  html { color-scheme: ${theme}; }
  body { margin: 0; background: ${page}; }
  .frame { box-sizing: border-box; max-width: 896px; margin: 24px auto; border: 1px solid ${border}; border-radius: 6px; }
  .markdown-body { box-sizing: border-box; padding: 32px; }
  @media (max-width: 767px) { .frame { margin: 0; border: 0; border-radius: 0; } .markdown-body { padding: 16px; } }
</style></head><body><div class="frame"><article class="markdown-body">${body}</article></div></body></html>`;
  const file = path.join(out, `readme-${theme}.html`);
  fs.writeFileSync(file, html);
  console.log(pathToFileURL(file).href);
}
