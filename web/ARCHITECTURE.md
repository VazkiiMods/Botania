# Botania Website

This is the Botania website, it's made using the Jekyll static site generator.

## Prep

1. Get Ruby and Bundler
2. Run `bundle config set path vendor` to instruct bundler to install Gems to this
   directory instead of trying to install globally
3. Install deps: `bundle install`
4. Update deps (if needed): Edit Gemfile and run `bundle update`

## Build
To build: `bundle exec jekyll build`

To build and push: Run `scripts/syncweb.sh` from the repository root

## Notes
Any *.php files in here are redirects for legacy links. New *.php files should not be introduced.
