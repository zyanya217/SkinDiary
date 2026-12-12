# 膚日記

記錄膚況、管理手邊保養品、安排晚間保養的 Android app。自己和身邊的人使用。

## 目前進度
- [x] 專案骨架：主題、底部導覽、Hilt
- [x] 保養櫃：新增、編輯、刪除，依到期日排序，30 天內標示快到期
- [x] 膚況問卷：想改善的項目、膚質、目前狀況
- [x] 畫面文字集中在 `res/values/strings.xml`
- [x] 推薦規則和「今天」的晚間保養清單，可打勾記錄
- [x] 拍照紀錄和前後對比
- [x] 到期提醒：每天早上 9 點檢查，快到期和到期各通知一次
- [x] 照片分析：MediaPipe 找臉部區域，算 5 項指標，雷達圖顯示和基準的變化
- [ ] 第二版：條碼掃描

## 環境
- AGP 9.4.0、Gradle 9.8.2、Kotlin 2.4.20
- JDK 17 以上、SDK Platform 37.1
- minSdk 31

## 技術
Compose、Navigation Compose、ViewModel + StateFlow、Hilt、Room、DataStore、CameraX、MediaPipe Face Landmarker、WorkManager

## 結構
```
app/src/main/java/app/skindiary/
├─ data/        Room（產品、使用和膚況紀錄）、DataStore（問卷）、照片檔
├─ domain/      純 Kotlin 邏輯，不依賴 Android
├─ feature/     today、goals、shelf、diary
├─ navigation/  路由和底部導覽
└─ ui/          主題、共用元件、enum 對應的文字
```

## 開發慣例
- 畫面文字一律放 `strings.xml`
- `domain/` 不放文字和 Android 類別；enum 的顯示名稱在 `ui/Labels.kt` 對應
- `app/schemas/` 是 Room 的資料庫結構紀錄，要一起版控，升級資料庫時需要

## 測試
```bash
./gradlew testDebugUnitTest
```

## 推薦規則
程式在 `domain/Routine.kt`。

- 順序：潔面 → 化妝水 → 精華 → 乳液／乳霜；過期、防曬、「其他」類型不排
- 一晚最多一瓶功效產品
- 懷孕或哺乳、使用皮膚科藥物：不安排任何功效成分
- 刺痛脫皮：7 天內只做清潔和保濕
- 酸類：每週最多 2 次（敏感肌 1 次），兩次中間至少空 2 天
- 挑酸：粉刺、痘痘、毛孔優先水楊酸；暗沉優先杏仁酸；沒選這些項目就不排酸
- 不用酸的晚上排 A 醇，每週最多 2 次
- 過氧化苯、對苯二酚不自動安排
- 次數以「打勾」紀錄計算
- 只判斷勾選的成分，「其他成分」的文字不會判斷

本 app 只提供一般保養提醒，不做診斷或治療建議。

## 到期提醒
程式在 `domain/ExpiryReminder.kt`（規則）和 `notification/ExpiryReminderWorker.kt`（排程和通知）。

- 每天早上 9 點檢查一次；時間不保證精準，系統可能延後
- 到期前 30 天內通知一次、到期當天（或剛過期、7 天內）通知一次，同一瓶同一種提醒只通知一次
- 修改產品的期限會重新提醒
- 通知被關閉時不算已通知，之後開啟會補上
- Android 13 以上要在保養櫃畫面允許通知

## 照片分析
程式在 `domain/SkinAnalysis.kt`（算法）和 `data/record/SkinAnalyzer.kt`（臉部定位）。

- 在手機上執行，照片不會離開手機
- 臉部模型 `face_landmarker.task` 不進 Git，第一次建置時自動下載到 `app/src/main/assets/`（需要網路）
- 切出額頭、鼻子、兩頰四塊，分別算：泛紅（臉頰 a*）、出油（額頭和鼻子的高光比例）、暗沉（整體亮度）、瑕疵（臉頰局部偏紅斑塊數）、粗糙（臉頰細節變化量）
- 光線太暗、太亮、左右臉光線差太多、找不到臉時，該筆不計分
- 雷達圖只顯示和「基準」相比的變化（預設最早一筆有分數的，可在紀錄頁改），不是絕對分數
- 各項門檻是第一版的估計值，要用實際照片校正
- 同一個位置和光線拍，結果才有參考價值；這不是診斷

## 隱私
- 資料存在手機，沒有後端
- 照片分析在手機上完成，不上傳
- 照片存在 app 私有資料夾（`filesDir/photos/`），不進相簿，也排除在雲端備份和換機轉移之外
- 解除安裝或換手機後照片不會保留
- 問卷、產品和膚況紀錄的文字會跟著 Android 自動備份；還原後紀錄會顯示「找不到照片」
