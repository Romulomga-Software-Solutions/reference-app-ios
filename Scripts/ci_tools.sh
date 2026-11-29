#!/bin/sh
# What the runner's Mac needs (DECISOES 50), checked all at once, each gap with the command that fixes it there.
#   Scripts/ci_tools.sh                  Xcode, simctl, xcodegen, swiftlint, python3
#   Scripts/ci_tools.sh mutation         also swift-mutation-testing in ~/.local/bin
export PATH="/opt/homebrew/bin:$HOME/.local/bin:$PATH"
missing=0

for tool in xcodegen swiftlint python3; do
  command -v "$tool" >/dev/null || { echo "::error::$tool não está instalado no runner: brew install $tool"; missing=1; }
done

if [ "$1" = "mutation" ] && ! command -v swift-mutation-testing >/dev/null; then
  echo "::error::swift-mutation-testing não está em ~/.local/bin no runner: o comando está na skill testes-primeiro, 'Numa máquina nova' (.claude/skills/testes-primeiro/SKILL.md)"
  missing=1
fi

developer_dir=$(xcode-select -p 2>/dev/null || true)
case "$developer_dir" in
  *.app/Contents/Developer) ;;
  *) echo "::error::O xcode-select aponta para '$developer_dir', não para um Xcode: sudo xcode-select -s /Applications/Xcode.app"
     missing=1 ;;
esac

xcrun simctl help >/dev/null 2>&1 || {
  echo "::error::Sem simctl: instale o Xcode e um runtime de iOS (Xcode > Settings > Components)"
  missing=1
}

[ "$missing" = 0 ] || exit 1
xcodebuild -version
