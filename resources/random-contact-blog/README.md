# Random Contact blog

The blog at https://www.midhunhk.com/random-contact/, built with [Hexo](https://hexo.io). Needs Node 20.19 or newer.

```
npm ci                          install
npm run server                  preview at http://localhost:4000/random-contact/
npm run build                   build into public/
npx hexo new "Version 6.0"      start a new post
```

## Posts

Posts are in `source/_posts`. The file name becomes part of the URL, so don't rename a published post.

| Front matter | Use |
| --- | --- |
| `codename` | Release codename. Also adds the Google Play button |
| `summary` | One sentence for the post list, search results and link previews |
| `cover` | Optional image, such as `/images/v4_banner.png`. Without one, the post gets a triangle pattern generated from its codename and title |

## Publishing

`.github/workflows/blog.yml` builds and publishes the blog when a change to this folder reaches `main`.
It needs the repository's Settings > Pages > Source to be "GitHub Actions".
