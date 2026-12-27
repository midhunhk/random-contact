'use strict';

// Renders posts with markdown-it. Used directly because Hexo's Markdown plugins depend on
// outdated packages with known vulnerabilities.
const MarkdownIt = require('markdown-it');
const hljs = require('highlight.js/lib/common');

const markdown = new MarkdownIt({
  html: true,
  typographer: true,
  highlight: (code, language) =>
    hljs.getLanguage(language) ? hljs.highlight(code, { language }).value : ''
});

hexo.extend.renderer.register('md', 'html', data => markdown.render(data.text), true);
