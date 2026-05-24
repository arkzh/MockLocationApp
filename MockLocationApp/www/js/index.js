// 等待设备就绪
document.addEventListener('deviceready', onDeviceReady, false);

let isMocking = false;
let mockInterval = null;
let mockPosition = null;

// 保存原始的 getCurrentPosition 和 watchPosition
let originalGetCurrentPosition = null;
let originalWatchPosition = null;

function onDeviceReady() {
    console.log('Running cordova-' + cordova.platformId + '@' + cordova.version);
    
    // 绑定事件
    bindEvents();
    
    // 检查权限
    checkPermissions();
}

function bindEvents() {
    // 切换按钮
    const toggleBtn = document.getElementById('toggleBtn');
    toggleBtn.addEventListener('click', toggleMockLocation);
    
    // 预设位置按钮
    const presetBtns = document.querySelectorAll('.preset-btn');
    presetBtns.forEach(btn => {
        btn.addEventListener('click', function() {
            document.getElementById('longitude').value = this.dataset.lng;
            document.getElementById('latitude').value = this.dataset.lat;
            document.getElementById('altitude').value = this.dataset.alt;
        });
    });
}

function checkPermissions() {
    // 检查位置权限
    const permissions = cordova.plugins.permissions;
    
    permissions.checkPermission(permissions.ACCESS_FINE_LOCATION, function(status) {
        if (!status.hasPermission) {
            permissions.requestPermission(permissions.ACCESS_FINE_LOCATION, function() {
                console.log('位置权限已获取');
            }, function() {
                alert('需要位置权限才能使用模拟位置功能');
            });
        }
    });
}

function toggleMockLocation() {
    if (isMocking) {
        stopMockLocation();
    } else {
        startMockLocation();
    }
}

function startMockLocation() {
    const longitude = parseFloat(document.getElementById('longitude').value);
    const latitude = parseFloat(document.getElementById('latitude').value);
    const altitude = parseFloat(document.getElementById('altitude').value) || 0;
    
    // 验证输入
    if (isNaN(longitude) || isNaN(latitude)) {
        alert('请输入有效的经度和纬度');
        return;
    }
    
    if (longitude < -180 || longitude > 180) {
        alert('经度必须在 -180 到 180 之间');
        return;
    }
    
    if (latitude < -90 || latitude > 90) {
        alert('纬度必须在 -90 到 90 之间');
        return;
    }
    
    // 创建模拟位置对象
    mockPosition = {
        coords: {
            latitude: latitude,
            longitude: longitude,
            altitude: altitude,
            accuracy: 5.0,
            altitudeAccuracy: 5.0,
            heading: 0,
            speed: 0
        },
        timestamp: Date.now()
    };
    
    // 劫持 Geolocation API
    hijackGeolocation();
    
    isMocking = true;
    updateUI(true);
    
    // 显示提示
    showToast('模拟位置已启动');
}

function stopMockLocation() {
    // 恢复原始的 Geolocation API
    restoreGeolocation();
    
    isMocking = false;
    mockPosition = null;
    updateUI(false);
    
    showToast('模拟位置已停止');
}

function hijackGeolocation() {
    if (!navigator.geolocation) {
        console.error('Geolocation not supported');
        return;
    }
    
    // 保存原始方法
    if (!originalGetCurrentPosition) {
        originalGetCurrentPosition = navigator.geolocation.getCurrentPosition.bind(navigator.geolocation);
    }
    if (!originalWatchPosition) {
        originalWatchPosition = navigator.geolocation.watchPosition.bind(navigator.geolocation);
    }
    
    // 劫持 getCurrentPosition
    navigator.geolocation.getCurrentPosition = function(successCallback, errorCallback, options) {
        if (isMocking && mockPosition) {
            // 更新timestamp
            mockPosition.timestamp = Date.now();
            successCallback(mockPosition);
        } else {
            originalGetCurrentPosition(successCallback, errorCallback, options);
        }
    };
    
    // 劫持 watchPosition
    navigator.geolocation.watchPosition = function(successCallback, errorCallback, options) {
        if (isMocking && mockPosition) {
            // 立即返回模拟位置
            mockPosition.timestamp = Date.now();
            successCallback(mockPosition);
            
            // 定期更新
            const watchId = setInterval(function() {
                if (isMocking && mockPosition) {
                    mockPosition.timestamp = Date.now();
                    successCallback(mockPosition);
                }
            }, 2000);
            
            return watchId;
        } else {
            return originalWatchPosition(successCallback, errorCallback, options);
        }
    };
    
    // 劫持 clearWatch
    const originalClearWatch = navigator.geolocation.clearWatch.bind(navigator.geolocation);
    navigator.geolocation.clearWatch = function(watchId) {
        if (typeof watchId === 'number' && watchId > 100000) {
            clearInterval(watchId);
        } else {
            originalClearWatch(watchId);
        }
    };
}

function restoreGeolocation() {
    if (originalGetCurrentPosition) {
        navigator.geolocation.getCurrentPosition = originalGetCurrentPosition;
    }
    if (originalWatchPosition) {
        navigator.geolocation.watchPosition = originalWatchPosition;
    }
}

function updateUI(mocking) {
    const toggleBtn = document.getElementById('toggleBtn');
    const statusDot = document.getElementById('statusDot');
    const statusText = document.getElementById('statusText');
    
    if (mocking) {
        toggleBtn.textContent = '停止模拟位置';
        toggleBtn.classList.add('stop');
        statusDot.classList.add('active');
        statusText.textContent = '模拟位置运行中';
        statusText.style.color = '#4CAF50';
    } else {
        toggleBtn.textContent = '开启模拟位置';
        toggleBtn.classList.remove('stop');
        statusDot.classList.remove('active');
        statusText.textContent = '模拟位置已关闭';
        statusText.style.color = '#666';
    }
}

function showToast(message) {
    // 创建 toast 元素
    const toast = document.createElement('div');
    toast.style.cssText = `
        position: fixed;
        bottom: 100px;
        left: 50%;
        transform: translateX(-50%);
        background: rgba(0,0,0,0.8);
        color: white;
        padding: 12px 24px;
        border-radius: 24px;
        font-size: 14px;
        z-index: 10000;
        animation: fadeIn 0.3s ease;
    `;
    toast.textContent = message;
    document.body.appendChild(toast);
    
    // 3秒后移除
    setTimeout(function() {
        toast.style.animation = 'fadeOut 0.3s ease';
        setTimeout(function() {
            document.body.removeChild(toast);
        }, 300);
    }, 3000);
}

// 添加动画样式
const style = document.createElement('style');
style.textContent = `
    @keyframes fadeIn {
        from { opacity: 0; transform: translateX(-50%) translateY(20px); }
        to { opacity: 1; transform: translateX(-50%) translateY(0); }
    }
    @keyframes fadeOut {
        from { opacity: 1; transform: translateX(-50%) translateY(0); }
        to { opacity: 0; transform: translateX(-50%) translateY(20px); }
    }
`;
document.head.appendChild(style);

// 页面卸载时停止模拟
window.addEventListener('beforeunload', function() {
    if (isMocking) {
        stopMockLocation();
    }
});
