# 任务监控/虚拟座舱详细拆解

本文档补充实时遥测、视频协议与指令回执结构。

## 模块归属说明
机场/无人机监控如果作为独立页面，可复用本模块字段与接口；当前默认归属“任务监控/虚拟座舱”。

## 0. 模块补充清单（原型扩展）
- AI 识别结果面板
- 云台/相机控制（对焦/变焦/变焦回正/拍照/红外/广角）
- 喊话器与实时语音
- 机场/无人机直播画面与进入直播流程
- 监控信息/报警信息/任务进度/机场信息子面板字段

## 1. 实时遥测数据结构（建议）
字段：
- `taskId` `deviceId`
- `timestamp`：毫秒时间戳
- `lat` `lng`：经纬度
- `altitude`：高度
- `speed`：速度
- `heading`：航向
- `battery`：电量
- `signal`：信号强度

ws 推送示例：
```json
{
  "event": "telemetry_update",
  "data": {
    "taskId": "t_001",
    "deviceId": "d_001",
    "timestamp": 1768051200000,
    "lat": 31.23,
    "lng": 121.47,
    "altitude": 120,
    "speed": 8,
    "heading": 90,
    "battery": 78,
    "signal": 95
  }
}
```

## 2. 视频协议与播放结构（建议）
支持协议：
- HLS（`m3u8`）
- WebRTC（低延迟）
- RTMP（内部转码）

流信息结构：
- `streamId` `protocol` `url` `bitrate` `latency`
- `status`：`active` | `inactive`

接口示例：
```json
{
  "items": [
    {
      "streamId": "s_001",
      "protocol": "webrtc",
      "url": "webrtc://example/stream",
      "bitrate": 1200,
      "latency": 300,
      "status": "active"
    }
  ]
}
```

## 3. 指令回执结构（建议）
字段：
- `commandId` `taskId` `deviceId`
- `commandType`：`pause` `resume` `return` `land`
- `status`：`accepted` | `rejected` | `executed`
- `message`：回执说明
- `timestamp`：时间戳

回执示例：
```json
{
  "event": "command_result",
  "data": {
    "commandId": "c_001",
    "taskId": "t_001",
    "deviceId": "d_001",
    "commandType": "return",
    "status": "executed",
    "message": "return to home",
    "timestamp": 1768051300000
  }
}
```

## 3.1 任务监控子面板字段（建议）

### 监控信息（任务概况）
- `taskId` `taskName`
- `status` `progress` `eta`
- `startAt` `endAt`
- `routeId` `routeName`
- `deviceId` `deviceName`
- `pilotId` `pilotName`

### 报警信息
- `alertId` `level` `type`
- `message` `createdAt`
- `handled` `handledBy` `handledAt`

### 任务进度
- `percent`（0-100）
- `distanceDone` `distanceTotal`
- `timeUsed` `timeTotal`
- `checkpointIndex` `checkpointTotal`

### 机场信息
- `airportId` `name`
- `status`（`online`/`offline`/`maintenance`）
- `lat` `lng`
- `lastOnlineAt`

## 3.2 AI 识别结果结构（建议）
字段：
- `taskId` `streamId`
- `modelId` `modelVersion`
- `label` `score`
- `bbox`（`x` `y` `w` `h`，0-1 归一化）
- `snapshotUrl`
- `timestamp`

推送示例：
```json
{
  "event": "ai_detected",
  "data": {
    "taskId": "t_001",
    "streamId": "s_001",
    "modelId": "algo_person_v2",
    "modelVersion": "2.1.0",
    "label": "person",
    "score": 0.92,
    "bbox": { "x": 0.42, "y": 0.33, "w": 0.18, "h": 0.22 },
    "snapshotUrl": "https://minio.example.com/preview/ai_001.jpg",
    "timestamp": 1768051400000
  }
}
```

## 3.3 云台/相机控制指令（建议）
支持指令（示例）：
- `gimbal_pitch` `gimbal_yaw` `gimbal_center`
- `zoom_in` `zoom_out` `zoom_reset`
- `focus_near` `focus_far` `focus_auto`
- `capture_photo`
- `camera_infrared` `camera_wide`

请求示例：
```json
{
  "commandType": "zoom_in",
  "payload": { "step": 1 }
}
```

## 3.4 喊话器与实时语音（建议）

### 喊话器
- `voiceId` `text` `volume` `language`
- `status`：`queued` | `playing` | `finished` | `failed`

### 实时语音（半双工）
- `channelId` `operatorId`
- `status`：`open` | `closed`
- `startedAt` `endedAt`

## 3.5 直播画面与进入直播（建议）
字段：
- `liveId` `source`（`airport`/`uav`）
- `streamId` `protocol` `url`
- `status`：`active` | `inactive`

进入直播流程：
1. 前端请求 `GET /api/live/{sourceId}`
2. 后端返回流信息（若无流则返回错误码）
3. 前端打开播放器并监听断流事件

## 3.6 机场/无人机监控概览（建议）
字段：
- `monitorId` `source`（`airport`/`uav`）
- `name` `status`
- `alerts`（未处理数量）
- `streamId` `protocol` `url`

## 4. 验收要点
- 遥测刷新频率稳定（≤1s）
- 视频主画面切换延迟 < 1s
- 指令回执可追溯且状态准确
- AI 识别结果可实时展示并可回溯
- 云台/相机控制有状态回执与权限校验
- 语音/喊话可启停，冲突状态提示明确
