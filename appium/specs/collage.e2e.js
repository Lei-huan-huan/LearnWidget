const { execSync } = require('child_process');

const APP_PACKAGE = process.env.APP_PACKAGE || 'com.lhh.imagenvideoprocessingapp';
const TEST_IMAGE_DIR = '/sdcard/Download/test_collage';
const E2E_LOG_TAG = 'CollageE2E';

function resourceId(name) {
    return `${APP_PACKAGE}:id/${name}`;
}

function launchCollageTestMode() {
    execSync(`adb shell am force-stop ${APP_PACKAGE}`, { stdio: 'inherit' });
    execSync(
        [
            'adb shell am start -n',
            `${APP_PACKAGE}/.MainActivity`,
            '--ez skip_privacy true',
            '--es auto_nav collage',
            `--es test_image_dir ${TEST_IMAGE_DIR}`,
        ].join(' '),
        { stdio: 'inherit' },
    );
}

function clearLogcat() {
    execSync('adb logcat -c', { stdio: 'pipe' });
}

function logcatContains(text) {
    const output = execSync(`adb logcat -d -s ${E2E_LOG_TAG}:I`, {
        encoding: 'utf8',
        maxBuffer: 5 * 1024 * 1024,
    });
    return output.includes(text);
}

async function waitForLogcat(text, timeoutMs = 90000) {
    const start = Date.now();
    while (Date.now() - start < timeoutMs) {
        if (logcatContains(text)) {
            return true;
        }
        await new Promise((resolve) => setTimeout(resolve, 2000));
    }
    return false;
}

describe('拼图 E2E', () => {
    before(async () => {
        launchCollageTestMode();
        await driver.pause(3000);
    });

    it('应完成选图、拼图预览与导出', async () => {
        const collageTitle = await $(`android=new UiSelector().text("拼图")`);
        await collageTitle.waitForDisplayed({ timeout: 30000 });

        const exportButton = await $(`android=new UiSelector().resourceId("${resourceId('buttonExport')}")`);
        await exportButton.waitForDisplayed({ timeout: 30000 });
        await exportButton.waitForEnabled({ timeout: 60000 });

        clearLogcat();
        await driver.updateSettings({ waitForIdleTimeout: 0 });
        await exportButton.click();

        const exported = await waitForLogcat('export_success', 90000);
        expect(exported).toBe(true);
    });
});
