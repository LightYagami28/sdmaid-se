#!/bin/sh
CROWDIN_PERSONAL_TOKEN="$(cat ~/.config/projects/eu.darken.sdmse/crowdin.key)"
export CROWDIN_PERSONAL_TOKEN
alias crowdin-cli='java -jar crowdin-cli.jar'
crowdin-cli "$@"
