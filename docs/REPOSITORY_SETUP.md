# Repository Setup

The GitHub repository has been renamed to `trevorb158/public-service-reporting-system` from `trevorb158/social-media-scheduler`. The local project folder is `/home/trevor/Projects/public-service-reporting-system`. Trevor runs the commands below; do not paste credentials or one-time codes into chat.

## 1. Confirm the GitHub repository name

In Terminal, run:

```bash
gh repo view trevorb158/public-service-reporting-system --json name,url
```

This read-only command should show the new repository name and URL. You can also verify the name in the browser.

## 2. Inspect the local folder before initialization

```bash
cd /home/trevor/Projects/public-service-reporting-system
git rev-parse --show-toplevel
git status --short --branch
ls -la .git
```

Earlier, `git status` said “not a git repository.” Check whether `.git` exists in your terminal. Share the output before initializing anything. Do not delete or reset anything.

## 3. Initialize and attach the renamed remote after inspection

Once the local `.git` state is understood, we will choose the next command. If it is confirmed safe to initialize, run these one at a time and check each result:

```bash
git init -b main
git remote add origin https://github.com/trevorb158/public-service-reporting-system.git
git status --short --branch
```

If Git reports that `origin` already exists, inspect it before changing it. Do not use `git remote remove`, delete `.git`, or force push as a first response. Run these commands one at a time and check the output before moving on.

## 4. Review before the first push

Before staging, confirm that `git status` does not list `.env`, credentials, uploads, database dumps, supplied SRS files, or old proposal documents. Stage only the intended Markdown and source files. Trevor should review the staged file list before committing or pushing.
