# 本地三文件曲包（v2）

准备同一目录下的 `manifest.json`、`score.json`、`practices.json`，然后运行：

```sh
python -m pip install -r scripts/song_package/requirements.txt
python scripts/song-package.py build --input my-song --output my-song.gpractice
```

成品文件名统一为 `<name>.gpractice`，制包时直接写入该路径，不额外追加 `.zip`。`.gpractice` 内部为 `ZIP_DEFLATED` 压缩容器，根目录平放 UTF-8 的 `manifest.json`、`score.json`、`practices.json`，不套子文件夹。

## `manifest.json` 示例

乐谱主体仍沿用 `scoreSchemaVersion 1`：

```json
{
  "format": "guitar-practice-song",
  "formatVersion": {"major": 2, "minor": 0},
  "scoreSchemaVersion": {"major": 1, "minor": 0},
  "packageId": "local.my-song",
  "revision": 1,
  "display": {"title": "我的练习", "author": "自制", "summary": ""}
}
```

## 编写与导入规则

- **极简三文件**：不再使用旧 v1 的 `review`、`provenance`、`files`、`requires`。App 统一按三文件读取，导入外部旧五文件包时自动忽略冗余审核字段。批量转换旧包：
  `python scripts/convert-song-packages-v2.py <旧包目录> --output-dir <新包目录>`
- **自动推导与校验**：作者输入可省略 MIDI、可精确推导的常规/附点 `written`、空的可选集合、速度与练习坐标 `offset`（无速度默认 120 BPM，`end.offset` 缺省为目标小节末尾）。已写字段仍按乐理事实严格校验；确定的空拍自动补休止，不猜测连音组写法。
- **更新与历史恢复**：改谱后重新 `build` 即可覆盖输出；导入同 `packageId`（无论同修订或新修订）均可激活新内容。曲库按整包哈希保留修订历史，可通过管理界面的回退按钮恢复旧版；已开始的播放会话不受后台切换影响。

## 伴奏曲包扩展：主轨静音

伴奏曲包可在 `practices.json` 根对象的 `extensions` 中声明：

```json
"extensions": {"playback.mute-main-track": "true"}
```

- `mainTrackId` 仍指定唯一显示 TAB 和指板提示的主轨，`mixTrackIds` 包含主轨及所有伴奏轨。
- 启用后仅静音主轨，伴奏沿用现有音乐音量；播放、暂停、速度与循环由同一播放器统一控制。
- 省略该扩展时保持所有参与轨道正常发声（要求 App `1.4.9` / `versionCode 119` 及以上）。

## 曲库分类扩展：`library.category`

曲包可在 `manifest.json` 根对象的 `extensions` 中显式声明曲库分类：

```json
"extensions": {"library.category": "song"}
```

- 可选值为 `"song"`（歌曲）或 `"teaching"`（教学）。
- 曲库筛选优先读取 `library.category`，确保附带技巧说明的歌曲仍归入「歌曲」、无 `teaching` 字段的纯音阶基本功仍归入「教学」。
- 未声明该字段的外部旧包继续按 `practices.json` 的 `lesson` / `teaching` 元数据自动回退推断。

