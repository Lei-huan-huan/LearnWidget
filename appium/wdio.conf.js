const path = require('path');

const APP_PACKAGE = 'com.lhh.imagenvideoprocessingapp';
const APP_ACTIVITY = '.MainActivity';

exports.config = {
    runner: 'local',
    port: 4723,
    specs: ['./specs/**/*.js'],
    maxInstances: 1,
    capabilities: [
        {
            platformName: 'Android',
            'appium:automationName': 'UiAutomator2',
            'appium:deviceName': 'Android',
            'appium:appPackage': APP_PACKAGE,
            'appium:appActivity': APP_ACTIVITY,
            'appium:autoGrantPermissions': true,
            'appium:noReset': false,
            'appium:fullReset': false,
            'appium:newCommandTimeout': 180,
            'appium:settings[waitForIdleTimeout]': 500,
            'appium:settings[actionAcknowledgmentTimeout]': 0,
            'appium:optionalIntentArguments':
                '-ez skip_privacy true -es auto_nav collage -es test_image_dir /sdcard/Download/test_collage',
        },
    ],
    logLevel: 'info',
    bail: 0,
    waitforTimeout: 15000,
    connectionRetryTimeout: 120000,
    connectionRetryCount: 2,
    services: [
        [
            'appium',
            {
                args: {
                    relaxedSecurity: true,
                },
            },
        ],
    ],
    framework: 'mocha',
    reporters: ['spec'],
    mochaOpts: {
        ui: 'bdd',
        timeout: 180000,
    },
    onPrepare() {
        process.env.APP_PACKAGE = APP_PACKAGE;
        process.env.APP_ACTIVITY = APP_ACTIVITY;
    },
};
