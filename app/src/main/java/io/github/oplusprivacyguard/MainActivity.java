package io.github.oplusprivacyguard;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ScrollView;
import android.widget.TextView;

/**
 * Lightweight launcher UI summarizing intercepted packages and activation steps.
 */
public class MainActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        ScrollView scrollView = new ScrollView(this);
        TextView textView = new TextView(this);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        textView.setPadding(pad, pad, pad, pad);
        textView.setTextSize(14f);
        textView.setText(buildSummaryText());

        scrollView.addView(textView);
        setContentView(scrollView);
    }

    private String buildSummaryText() {
        return "OplusPrivacyGuard v1.0.0\n"
                + "适配版本参考: realme RMX8899 (RMX8899_16.0.9.410(CN01))\n\n"
                + "请在 LSPosed 管理器中启用本模块，并确认以下 11 个作用域均已勾选，然后重启对应系统进程或整机：\n\n"
                + "1. com.oplus.statistics.rom\n"
                + "   - 拦截 DCS UploadThread 上传及用户体验关闭后的 AppList/DAU 绕过上报\n\n"
                + "2. com.oplus.pantanal.ums\n"
                + "   - 拦截 GPS/Wi-Fi 列表上报 (report_position & DCS 201560302)、脱敏短信样本上报 (sms-model/v1/upload)、已装应用分类上传 (getCategorys)\n\n"
                + "3. com.opos.ads\n"
                + "   - 覆盖默认开启的广告权限控制并清空 JSCommonEngine 设备标识符暴露\n\n"
                + "4. com.heytap.market\n"
                + "   - 拦截秒针广告监测 (MZMonitorImpl)、Nearx TrackApi 上报及使用推送埋点\n\n"
                + "5. com.heytap.openid\n"
                + "   - 拦截 DcsHelper 多用户 OAID 遍历上报与 IdentifyManager 联网注册请求\n\n"
                + "6. com.oplus.deepthinker\n"
                + "   - 拦截 28 类 EventPacket DCS 上传、POI 统计、API Track、Metis 实验统计与 OBus 标签上报（保留本地闪记通知匹配）\n\n"
                + "7. com.oplus.dmp\n"
                + "   - 拦截 OpenClaw/Browser 文件打包上传 (u.bot.heytapmobi.com) 与 HLog 远程日志打捞上传\n\n"
                + "8. com.android.packageinstaller\n"
                + "   - 拦截安装时的云端接口请求与 OUID 推荐请求，不影响本地正常装包\n\n"
                + "9. com.oplus.metis\n"
                + "   - 拦截后台剪贴板监听注册 (ClipBoardCollector -> Epona) 与双重 Base64+AES128 剪贴板文本 DCS 上报 (event_clipboard_text)\n\n"
                + "10. com.coloros.colordirectservice\n"
                + "   - 拦截小布识屏剪贴板/文本意图埋点及 screen-report-cn 上报开关\n\n"
                + "11. com.oplus.olc（可选）\n"
                + "   - 拦截远程 MCS 日志抓取指令处理与崩溃日志重试上传检查\n\n"
                + "日志查看: adb logcat | grep OplusPrivacyGuard\n";
    }
}
