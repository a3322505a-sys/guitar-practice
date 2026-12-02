# SoundFont 生产原料

`soundfont-source/guitar-nylon/` 保留当前正式 `app/src/main/assets/sonivox.sf2` 所使用的 22 份 CC0 尼龙弦 PCM 原料、原始许可、来源说明与逐文件 SHA-256 清单。

## 重新生成与校验命令

使用固定的 AlphaTab 1.8.4 AAR 与 Python 标准库即可重建或校验 `sonivox.sf2`（日常构建 APK 无需执行）：

```text
python scripts/build-practice-soundfont.py path/to/alphaTab-1.8.4.aar
python scripts/build-practice-soundfont.py path/to/alphaTab-1.8.4.aar --check
```

脚本同步生成 `app/src/main/assets/sonivox.sf2` 及 `app/src/main/assets/third-party/nylon/` 下的许可、README 与 manifest 副本。如需从上游重新拉取并转换原始 FLAC 录音，可运行 `scripts/prepare-nylon.py`（需 numpy/scipy/soundfile）。

当前基线 SoundFont SHA-256：`02ab9f358d1d79906e07ba8eb1d08993addfa3f23a9aaebea51e4589379a2bf8`。
