'use strict';

// Renders posts with markdown-it. Used directly because Hexo's Markdown plugins depend on
// outdated packages with known vulnerabilities.
const MarkdownIt = require('markdown-it');

const markdown = new MarkdownIt({ html: true, typographer: true });

hexo.extend.renderer.register('md', 'html', data => markdown.render(data.text), true);
