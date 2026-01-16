/**
 * 应用主逻辑
 */

// 全局变量
let currentPage = 'dashboard';
let currentCallPage = 1;
let currentSmsPage = 1;
let currentServiceFilter = 'active'; // 增值业务过滤状态: 'active' 或 'cancelled'
let allValueAddedServices = []; // 存储所有增值业务数据

// 全局图表实例存储
let dashboardCharts = {
    hourlyTrend: null,
    timeDistribution: null,
    callType: null,
    region: null
};

/**
 * 格式化日期
 */
function formatDate(date) {
    if (!date) return '';
    const d = new Date(date);
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
}

/**
 * 格式化日期时间
 */
function formatDateTime(datetime) {
    if (!datetime) return '';
    const d = new Date(datetime);
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    const hour = String(d.getHours()).padStart(2, '0');
    const minute = String(d.getMinutes()).padStart(2, '0');
    const second = String(d.getSeconds()).padStart(2, '0');
    return `${year}-${month}-${day} ${hour}:${minute}:${second}`;
}

/**
 * 验证手机号格式（11位数字）
 */
function validatePhone(phone) {
    if (!phone) return true; // 空值允许（查询全部）
    const phoneRegex = /^1[3-9]\d{9}$/; // 以1开头，第二位3-9，总共11位数字
    return phoneRegex.test(phone);
}

/**
 * 显示完整手机号（不脱敏）
 */
function maskPhone(phone) {
    return phone; // 直接返回原手机号，不做脱敏处理
}

/**
 * 将秒数转换为"X分Y秒"格式
 */
function formatDuration(seconds) {
    if (!seconds || seconds <= 0) return '0秒';
    
    const minutes = Math.floor(seconds / 60);
    const remainingSeconds = Math.floor(seconds % 60);
    
    if (minutes === 0) {
        return `${remainingSeconds}秒`;
    } else if (remainingSeconds === 0) {
        return `${minutes}分钟`;
    } else {
        return `${minutes}分${remainingSeconds}秒`;
    }
}

/**
 * 获取前一天日期
 */
function getPreviousDate(dateStr) {
    const date = new Date(dateStr);
    date.setDate(date.getDate() - 1);
    return formatDate(date);
}

/**
 * 更新趋势显示
 */
function updateTrend(elementId, currentValue, previousValue, type = 'number') {
    const element = document.getElementById(elementId);
    if (!element) return;
    
    // 确保数值有效
    const current = Number(currentValue) || 0;
    const previous = Number(previousValue) || 0;
    
    const diff = current - previous;
    const isIncrease = diff > 0;
    const isDecrease = diff < 0;
    const isUnchanged = diff === 0;
    
    let displayValue;
    if (type === 'duration') {
        // 时长类型：显示秒数差异
        displayValue = Math.abs(Math.floor(diff)) + '秒';
    } else {
        // 数值类型：直接显示差值
        displayValue = Math.abs(Math.floor(diff)).toLocaleString();
    }
    
    if (isUnchanged) {
        element.innerHTML = `
            <span class="text-gray-500">较前日持平</span>
        `;
        element.className = 'flex items-center text-gray-500 text-sm';
    } else if (isIncrease) {
        element.innerHTML = `
            <i class="fa fa-arrow-up mr-1"></i>
            <span>${displayValue}</span>
            <span class="text-gray-500 ml-1">较前日</span>
        `;
        element.className = 'flex items-center text-success text-sm';
    } else {
        element.innerHTML = `
            <i class="fa fa-arrow-down mr-1"></i>
            <span>${displayValue}</span>
            <span class="text-gray-500 ml-1">较前日</span>
        `;
        element.className = 'flex items-center text-danger text-sm';
    }
}

/**
 * 显示无对比数据提示
 */
function showNoComparisonData(elementId) {
    const element = document.getElementById(elementId);
    if (!element) return;
    
    element.innerHTML = `
        <span class="text-gray-400">暂无前日数据</span>
    `;
    element.className = 'flex items-center text-gray-400 text-sm';
}

/**
 * 加载数据总览数据
 */
async function loadDashboardData() {
    try {
        const dateInput = document.querySelector('#dashboard-filters input[type="date"]');
        const statDate = dateInput ? dateInput.value : formatDate(new Date());
        
        if (!statDate) {
            alert('请选择查询日期');
            return;
        }
        
        const data = await API.dashboard.getData(statDate);
        
        // 获取前一天的数据用于对比
        const previousDate = getPreviousDate(statDate);
        let previousData = null;
        try {
            previousData = await API.dashboard.getData(previousDate);
        } catch (error) {
            console.warn('无法获取前一天数据:', error);
            previousData = null;
        }
        
        // 更新统计卡片和趋势
        if (data.callStats) {
            updateStatCard('total-calls', data.callStats.totalCalls || 0, 'number');
            updateStatCard('avg-duration', formatDuration(data.callStats.avgDuration || 0), 'text');
            
            // 更新趋势 - 检查前日数据是否有效
            if (previousData && previousData.callStats && 
                previousData.callStats.totalCalls !== null && previousData.callStats.totalCalls !== undefined) {
                updateTrend('total-calls-trend', data.callStats.totalCalls, previousData.callStats.totalCalls);
            } else {
                showNoComparisonData('total-calls-trend');
            }
            
            if (previousData && previousData.callStats && 
                previousData.callStats.avgDuration !== null && previousData.callStats.avgDuration !== undefined) {
                updateTrend('avg-duration-trend', data.callStats.avgDuration, previousData.callStats.avgDuration, 'duration');
            } else {
                showNoComparisonData('avg-duration-trend');
            }
        } else {
            updateStatCard('total-calls', 0, 'number');
            updateStatCard('avg-duration', '0秒', 'text');
            showNoComparisonData('total-calls-trend');
            showNoComparisonData('avg-duration-trend');
        }
        
        if (data.userStats) {
            updateStatCard('active-users', data.userStats.activeUserCount || 0, 'number');
            
            // 更新趋势 - 检查前日数据是否有效
            if (previousData && previousData.userStats && 
                previousData.userStats.activeUserCount !== null && previousData.userStats.activeUserCount !== undefined) {
                updateTrend('active-users-trend', data.userStats.activeUserCount, previousData.userStats.activeUserCount);
            } else {
                showNoComparisonData('active-users-trend');
            }
        } else {
            updateStatCard('active-users', 0, 'number');
            showNoComparisonData('active-users-trend');
        }
        
        if (data.smsStats) {
            updateStatCard('total-sms', data.smsStats.totalSms || 0, 'number');
            
            // 更新趋势 - 检查前日数据是否有效
            if (previousData && previousData.smsStats && 
                previousData.smsStats.totalSms !== null && previousData.smsStats.totalSms !== undefined) {
                updateTrend('total-sms-trend', data.smsStats.totalSms, previousData.smsStats.totalSms);
            } else {
                showNoComparisonData('total-sms-trend');
            }
        } else {
            updateStatCard('total-sms', 0, 'number');
            showNoComparisonData('total-sms-trend');
        }
        
        // 更新图表
        updateDashboardCharts(data);
    } catch (error) {
        console.error('加载数据总览失败:', error);
        alert('加载数据失败: ' + error.message);
    }
}

/**
 * 更新统计卡片
 */
function updateStatCard(elementId, value, type) {
    const element = document.getElementById(elementId);
    if (element) {
        if (type === 'number') {
            element.textContent = typeof value === 'number' ? value.toLocaleString() : value;
            element.classList.remove('text-gray-400');
            element.classList.add('text-dark');
        } else {
            element.textContent = value;
            element.classList.remove('text-gray-400');
            element.classList.add('text-dark');
        }
    }
}

/**
 * 更新数据总览图表
 */
function updateDashboardCharts(data) {
    // 1. 更新小时分布图（各时段通话分布）
    if (data.hourlyDistribution && data.hourlyDistribution.length > 0) {
        updateTimeDistributionChart(data.hourlyDistribution);
    }
    
    // 2. 更新通话类型占比图
    if (data.callTypeStats) {
        updateCallTypeChart(data.callTypeStats);
    }
    
    // 3. 更新地域分布图
    if (data.regionDistribution && data.regionDistribution.length > 0) {
        updateRegionChart(data.regionDistribution);
    }
    
    // 注意：当日时段通话量趋势图使用小时分布数据
    if (data.hourlyDistribution && data.hourlyDistribution.length > 0) {
        updateHourlyTrendChart(data.hourlyDistribution);
    }
}

/**
 * 更新当日时段通话量趋势图
 */
function updateHourlyTrendChart(hourlyData) {
    if (!dashboardCharts.hourlyTrend) return;
    
    const labels = hourlyData.map(item => `${item.hourOfDay}:00`);
    const data = hourlyData.map(item => item.callCount);
    
    dashboardCharts.hourlyTrend.data.labels = labels;
    dashboardCharts.hourlyTrend.data.datasets[0].data = data;
    dashboardCharts.hourlyTrend.update();
}

/**
 * 更新各时段通话分布图
 */
function updateTimeDistributionChart(hourlyData) {
    if (!dashboardCharts.timeDistribution) return;
    
    // 将24小时数据分组为8个时段
    const timeRanges = [
        { label: '0-3', start: 0, end: 2 },
        { label: '3-6', start: 3, end: 5 },
        { label: '6-9', start: 6, end: 8 },
        { label: '9-12', start: 9, end: 11 },
        { label: '12-15', start: 12, end: 14 },
        { label: '15-18', start: 15, end: 17 },
        { label: '18-21', start: 18, end: 20 },
        { label: '21-24', start: 21, end: 23 }
    ];
    
    const groupedData = timeRanges.map(range => {
        const total = hourlyData
            .filter(item => item.hourOfDay >= range.start && item.hourOfDay <= range.end)
            .reduce((sum, item) => sum + item.callCount, 0);
        return total;
    });
    
    dashboardCharts.timeDistribution.data.labels = timeRanges.map(r => r.label);
    dashboardCharts.timeDistribution.data.datasets[0].data = groupedData;
    dashboardCharts.timeDistribution.update();
}

/**
 * 更新通话类型占比图
 */
function updateCallTypeChart(typeStats) {
    if (!dashboardCharts.callType) return;
    
    const data = [
        typeStats.localCalls || 0,
        typeStats.longCalls || 0,
        typeStats.internationalCalls || 0,
        typeStats.videoCalls || 0
    ];
    
    dashboardCharts.callType.data.datasets[0].data = data;
    dashboardCharts.callType.update();
}

/**
 * 更新地域分布图
 */
function updateRegionChart(regionData) {
    if (!dashboardCharts.region) return;
    
    const labels = regionData.map(item => item.region);
    const data = regionData.map(item => item.callCount);
    
    // 生成渐变颜色
    const colors = data.map((_, index) => {
        const opacity = 0.8 - (index * 0.1);
        return `rgba(22, 93, 255, ${Math.max(opacity, 0.1)})`;
    });
    
    dashboardCharts.region.data.labels = labels;
    dashboardCharts.region.data.datasets[0].data = data;
    dashboardCharts.region.data.datasets[0].backgroundColor = colors;
    dashboardCharts.region.update();
}

/**
 * 查询通话记录
 */
async function queryCallRecords(page = 1) {
    try {
        currentCallPage = page;
        
        const phoneNum = document.getElementById('call-phone').value.trim();
        
        // 验证手机号格式
        if (!validatePhone(phoneNum)) {
            alert('手机号格式不正确，请输入11位数字的手机号！');
            return;
        }
        
        const params = {
            callType: document.getElementById('call-type').value,
            startDate: document.getElementById('call-start-date').value,
            endDate: document.getElementById('call-end-date').value,
            status: document.getElementById('call-status').value,
            page: currentCallPage,
            pageSize: 10
        };
        
        // 只有当手机号不为空时才添加到参数中
        if (phoneNum) {
            params.phoneNum = phoneNum;
        }
        
        const data = await API.callRecord.query(params);
        
        // 检查是否有数据
        if (!data.records || data.records.length === 0) {
            if (phoneNum) {
                alert(`手机号 ${phoneNum} 未查询到通话记录，请确认手机号是否正确！`);
            } else {
                alert('未查询到任何通话记录！');
            }
        }
        
        // 显示列表视图，隐藏分析视图
        document.querySelector('.call-records-list').classList.remove('hidden');
        document.querySelector('.call-records-analysis').classList.add('hidden');
        
        // 更新表格
        updateCallRecordsTable(data.records, phoneNum || '全部');
        updatePagination(data.page, data.totalPages, data.total, 'call');
    } catch (error) {
        console.error('查询通话记录失败:', error);
        alert('查询失败: ' + error.message);
    }
}

/**
 * 更新通话记录表格
 */
function updateCallRecordsTable(records, phoneNum) {
    const tbody = document.querySelector('.call-records-list tbody');
    if (!tbody) return;
    
    if (!records || records.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="7" class="px-6 py-8 text-center text-gray-500">
                    <i class="fa fa-inbox text-4xl mb-2 block text-gray-300"></i>
                    <p>暂无数据</p>
                </td>
            </tr>
        `;
        return;
    }
    
    tbody.innerHTML = records.map(record => {
        // 如果phoneNum是"全部"或为空，显示主叫号码和被叫号码
        let displayPhone, otherNumber;
        if (phoneNum === '全部' || !phoneNum) {
            displayPhone = record.callerNumber;
            otherNumber = record.calleeNumber;
        } else {
            // 如果指定了手机号，判断是主叫还是被叫
            const isCaller = record.callerNumber === phoneNum;
            displayPhone = phoneNum;
            otherNumber = isCaller ? record.calleeNumber : record.callerNumber;
        }
        
        return `
            <tr class="table-row-hover">
                <td class="px-6 py-4 whitespace-nowrap text-sm font-medium text-gray-900">${maskPhone(displayPhone)}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-500">${maskPhone(otherNumber)}</td>
                <td class="px-6 py-4 whitespace-nowrap">
                    <span class="px-2 inline-flex text-xs leading-5 font-semibold rounded-full ${getCallTypeClass(record.callType)}">
                        ${getCallTypeText(record.callType)}
                    </span>
                </td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-500">${formatDateTime(record.callTime)}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-500">${record.durationStr || '0秒'}</td>
                <td class="px-6 py-4 whitespace-nowrap">
                    <span class="px-2 inline-flex text-xs leading-5 font-semibold rounded-full ${getStatusClass(record.status)}">
                        ${getStatusText(record.status)}
                    </span>
                </td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-500">
                    <button class="text-primary hover:text-primary/80 mr-3">详情</button>
                </td>
            </tr>
        `;
    }).join('');
}

/**
 * 获取通话类型样式
 */
function getCallTypeClass(type) {
    const classMap = {
        'local': 'bg-blue-100 text-blue-800',
        'long': 'bg-purple-100 text-purple-800',
        'international': 'bg-red-100 text-red-800',
        'video': 'bg-green-100 text-green-800'
    };
    return classMap[type] || 'bg-gray-100 text-gray-800';
}

/**
 * 获取通话类型文本
 */
function getCallTypeText(type) {
    const textMap = {
        'local': '本地通话',
        'long': '国内长途',
        'international': '国际长途',
        'video': '视频通话'
    };
    return textMap[type] || type;
}

/**
 * 获取状态样式
 */
function getStatusClass(status) {
    const classMap = {
        'connected': 'bg-green-100 text-green-800',
        'missed': 'bg-yellow-100 text-yellow-800',
        'unconnected': 'bg-yellow-100 text-yellow-800',
        'sent': 'bg-green-100 text-green-800',
        'received': 'bg-green-100 text-green-800',
        'unreceived': 'bg-yellow-100 text-yellow-800',
        'unread': 'bg-yellow-100 text-yellow-800'
    };
    return classMap[status] || 'bg-gray-100 text-gray-800';
}

/**
 * 获取状态文本
 */
function getStatusText(status) {
    const textMap = {
        'connected': '已接通',
        'missed': '未接通',
        'unconnected': '未接通',
        'sent': '已发送',
        'received': '已接收',
        'unreceived': '未接收',
        'unread': '未读'
    };
    return textMap[status] || status;
}

/**
 * 更新分页
 */
function updatePagination(currentPage, totalPages, total, type) {
    const container = document.querySelector(`.${type === 'call' ? 'call' : 'sms'}-records-list`);
    if (!container) return;
    
    // 更新记录范围显示
    const paginationInfo = container.querySelector('p.text-sm.text-gray-700');
    if (paginationInfo) {
        const pageSize = 10;
        const start = total > 0 ? (currentPage - 1) * pageSize + 1 : 0;
        const end = Math.min(currentPage * pageSize, total);
        paginationInfo.innerHTML = `
            显示第 <span class="font-medium">${start}</span> 至 <span class="font-medium">${end}</span> 条，共 <span class="font-medium">${total}</span> 条记录
        `;
    } else {
        console.warn('未找到分页信息元素:', type);
    }
    
    // 更新分页按钮
    const paginationNav = container.querySelector('nav[aria-label="Pagination"]');
    if (paginationNav && totalPages > 0) {
        let buttonsHTML = `
            <button class="pagination-prev relative inline-flex items-center px-2 py-2 rounded-l-md border border-gray-300 bg-white text-sm font-medium text-gray-500 hover:bg-gray-50 ${currentPage === 1 ? 'opacity-50 cursor-not-allowed' : ''}" ${currentPage === 1 ? 'disabled' : ''}>
                <span class="sr-only">上一页</span>
                <i class="fa fa-chevron-left text-xs"></i>
            </button>
        `;
        
        // 生成页码按钮
        const maxButtons = 5;
        let startPage = Math.max(1, currentPage - 2);
        let endPage = Math.min(totalPages, startPage + maxButtons - 1);
        
        if (endPage - startPage < maxButtons - 1) {
            startPage = Math.max(1, endPage - maxButtons + 1);
        }
        
        // 第一页
        if (startPage > 1) {
            buttonsHTML += `
                <button class="pagination-page relative inline-flex items-center px-4 py-2 border border-gray-300 bg-white text-sm font-medium text-gray-700 hover:bg-gray-50" data-page="1">
                    1
                </button>
            `;
            if (startPage > 2) {
                buttonsHTML += `
                    <span class="relative inline-flex items-center px-4 py-2 border border-gray-300 bg-white text-sm font-medium text-gray-700">
                        ...
                    </span>
                `;
            }
        }
        
        // 中间页码
        for (let i = startPage; i <= endPage; i++) {
            buttonsHTML += `
                <button class="pagination-page relative inline-flex items-center px-4 py-2 border border-gray-300 ${i === currentPage ? 'bg-primary text-white' : 'bg-white text-gray-700 hover:bg-gray-50'} text-sm font-medium" data-page="${i}">
                    ${i}
                </button>
            `;
        }
        
        // 最后一页
        if (endPage < totalPages) {
            if (endPage < totalPages - 1) {
                buttonsHTML += `
                    <span class="relative inline-flex items-center px-4 py-2 border border-gray-300 bg-white text-sm font-medium text-gray-700">
                        ...
                    </span>
                `;
            }
            buttonsHTML += `
                <button class="pagination-page relative inline-flex items-center px-4 py-2 border border-gray-300 bg-white text-sm font-medium text-gray-700 hover:bg-gray-50" data-page="${totalPages}">
                    ${totalPages}
                </button>
            `;
        }
        
        buttonsHTML += `
            <button class="pagination-next relative inline-flex items-center px-2 py-2 rounded-r-md border border-gray-300 bg-white text-sm font-medium text-gray-500 hover:bg-gray-50 ${currentPage === totalPages ? 'opacity-50 cursor-not-allowed' : ''}" ${currentPage === totalPages ? 'disabled' : ''}>
                <span class="sr-only">下一页</span>
                <i class="fa fa-chevron-right text-xs"></i>
            </button>
        `;
        
        paginationNav.innerHTML = buttonsHTML;
        
        // 绑定事件
        const prevBtn = paginationNav.querySelector('.pagination-prev');
        const nextBtn = paginationNav.querySelector('.pagination-next');
        const pageButtons = paginationNav.querySelectorAll('.pagination-page');
        
        if (prevBtn && currentPage > 1) {
            prevBtn.addEventListener('click', () => {
                if (type === 'call') {
                    queryCallRecords(currentPage - 1);
                } else {
                    querySmsRecords(currentPage - 1);
                }
            });
        }
        
        if (nextBtn && currentPage < totalPages) {
            nextBtn.addEventListener('click', () => {
                if (type === 'call') {
                    queryCallRecords(currentPage + 1);
                } else {
                    querySmsRecords(currentPage + 1);
                }
            });
        }
        
        pageButtons.forEach(btn => {
            btn.addEventListener('click', () => {
                const page = parseInt(btn.dataset.page);
                if (type === 'call') {
                    queryCallRecords(page);
                } else {
                    querySmsRecords(page);
                }
            });
        });
    }
    
    // 存储分页状态
    if (type === 'call') {
        window.callPaginationState = { currentPage, totalPages, total };
    } else {
        window.smsPaginationState = { currentPage, totalPages, total };
    }
}

/**
 * 通话分析
 */
async function analyzeCallRecords() {
    try {
        const phoneNum = document.getElementById('call-phone').value.trim();
        
        // 手机号验证
        if (!phoneNum) {
            alert('请输入手机号进行分析');
            return;
        }
        
        // 验证手机号格式
        if (!validatePhone(phoneNum)) {
            alert('手机号格式不正确，请输入11位数字的手机号！');
            return;
        }
        
        const params = {
            phoneNum: phoneNum,
            startDate: document.getElementById('call-start-date').value,
            endDate: document.getElementById('call-end-date').value,
            timeDimension: 'day'
        };
        
        const data = await API.callRecord.analysis(params);
        
        // 检查是否有数据
        const hasData = (data.typeDistribution && data.typeDistribution.length > 0) ||
                       (data.durationDistribution && data.durationDistribution.length > 0) ||
                       (data.dailyTrend && data.dailyTrend.length > 0);
        
        if (!hasData) {
            alert('暂无分析数据');
            return;
        }
        
        // 显示分析视图
        document.querySelector('.call-records-list').classList.add('hidden');
        document.querySelector('.call-records-analysis').classList.remove('hidden');
        
        // 更新分析图表
        updateCallAnalysisCharts(data);
    } catch (error) {
        console.error('通话分析失败:', error);
        // 只在不是因为手机号为空的情况下显示错误
        if (error.message && !error.message.includes('手机号')) {
            alert('分析失败: ' + error.message);
        }
    }
}

/**
 * 更新通话分析图表
 */
function updateCallAnalysisCharts(data) {
    // 1. 更新通话类型分布图
    if (data.typeDistribution && data.typeDistribution.length > 0) {
        updateCallTypeAnalysisChart(data.typeDistribution);
    }
    
    // 2. 更新通话时长分布图
    if (data.durationDistribution && data.durationDistribution.length > 0) {
        updateCallDurationAnalysisChart(data.durationDistribution);
    }
    
    // 3. 更新每日通话趋势图
    if (data.dailyTrend && data.dailyTrend.length > 0) {
        updateDailyCallTrendChart(data.dailyTrend);
    }
}

/**
 * 更新通话类型分析图
 */
function updateCallTypeAnalysisChart(typeDistribution) {
    const canvas = document.getElementById('callTypeAnalysisChart');
    if (!canvas) return;
    
    // 销毁旧图表（如果存在）
    const existingChart = Chart.getChart(canvas);
    if (existingChart) {
        existingChart.destroy();
    }
    
    const ctx = canvas.getContext('2d');
    
    const labels = typeDistribution.map(item => {
        const typeMap = {
            'local': '本地通话',
            'long': '国内长途',
            'international': '国际长途',
            'video': '视频通话'
        };
        return typeMap[item.callType] || item.callType;
    });
    const data = typeDistribution.map(item => item.count);
    
    new Chart(ctx, {
        type: 'pie',
        data: {
            labels: labels,
            datasets: [{
                data: data,
                backgroundColor: ['#165DFF', '#722ED1', '#F5222D', '#52C41A']
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'bottom'
                }
            }
        }
    });
}

/**
 * 更新通话时长分析图
 */
function updateCallDurationAnalysisChart(durationDistribution) {
    const canvas = document.getElementById('callDurationAnalysisChart');
    if (!canvas) return;
    
    // 销毁旧图表（如果存在）
    const existingChart = Chart.getChart(canvas);
    if (existingChart) {
        existingChart.destroy();
    }
    
    const ctx = canvas.getContext('2d');
    
    const labels = durationDistribution.map(item => item.durationRange);
    const data = durationDistribution.map(item => item.count);
    
    new Chart(ctx, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [{
                label: '通话次数',
                data: data,
                backgroundColor: '#165DFF'
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    beginAtZero: true
                }
            }
        }
    });
}

/**
 * 更新每日通话趋势图
 */
function updateDailyCallTrendChart(dailyTrend) {
    const canvas = document.getElementById('dailyCallTrendChart');
    if (!canvas) return;
    
    // 销毁旧图表（如果存在）
    const existingChart = Chart.getChart(canvas);
    if (existingChart) {
        existingChart.destroy();
    }
    
    const ctx = canvas.getContext('2d');
    
    const labels = dailyTrend.map(item => item.dateLabel || item.date);
    const data = dailyTrend.map(item => item.count);
    
    new Chart(ctx, {
        type: 'line',
        data: {
            labels: labels,
            datasets: [{
                label: '通话次数',
                data: data,
                borderColor: '#165DFF',
                backgroundColor: 'rgba(22, 93, 255, 0.1)',
                tension: 0.3,
                fill: true
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    beginAtZero: true,
                    ticks: {
                        stepSize: 2,
                        callback: function(value) {
                            if (Number.isInteger(value)) {
                                return value.toLocaleString();
                            }
                        }
                    }
                }
            }
        }
    });
}

/**
 * 查询短信记录
 */
async function querySmsRecords(page = 1) {
    try {
        currentSmsPage = page;
        
        const phoneNum = document.getElementById('sms-phone').value.trim();
        
        // 验证手机号格式
        if (!validatePhone(phoneNum)) {
            alert('手机号格式不正确，请输入11位数字的手机号！');
            return;
        }
        
        const params = {
            smsType: document.getElementById('sms-type').value,
            startDate: document.getElementById('sms-start-date').value,
            endDate: document.getElementById('sms-end-date').value,
            status: document.getElementById('sms-status').value,
            page: currentSmsPage,
            pageSize: 10
        };
        
        // 只有当手机号不为空时才添加到参数中
        if (phoneNum) {
            params.phoneNum = phoneNum;
        }
        
        const data = await API.smsRecord.query(params);
        
        // 检查是否有数据
        if (!data.records || data.records.length === 0) {
            if (phoneNum) {
                alert(`手机号 ${phoneNum} 未查询到短信记录，请确认手机号是否正确！`);
            } else {
                alert('未查询到任何短信记录！');
            }
        }
        
        // 显示列表视图，隐藏分析视图
        document.querySelector('.sms-records-list').classList.remove('hidden');
        document.querySelector('.sms-records-analysis').classList.add('hidden');
        
        // 更新表格
        updateSmsRecordsTable(data.records, phoneNum || '全部');
        updatePagination(data.page, data.totalPages, data.total, 'sms');
    } catch (error) {
        console.error('查询短信记录失败:', error);
        alert('查询失败: ' + error.message);
    }
}

/**
 * 更新短信记录表格
 */
function updateSmsRecordsTable(records, phoneNum) {
    const tbody = document.querySelector('.sms-records-list tbody');
    if (!tbody) return;
    
    if (!records || records.length === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="7" class="px-6 py-8 text-center text-gray-500">
                    <i class="fa fa-inbox text-4xl mb-2 block text-gray-300"></i>
                    <p>暂无数据</p>
                </td>
            </tr>
        `;
        return;
    }
    
    tbody.innerHTML = records.map(record => {
        // 如果phoneNum是"全部"或为空，显示发送号码和接收号码
        let displayPhone, otherNumber;
        if (phoneNum === '全部' || !phoneNum) {
            displayPhone = record.senderNumber;
            otherNumber = record.receiverNumber;
        } else {
            // 如果指定了手机号，判断是发送者还是接收者
            const isSender = record.senderNumber === phoneNum;
            displayPhone = phoneNum;
            otherNumber = isSender ? record.receiverNumber : record.senderNumber;
        }
        
        return `
            <tr class="table-row-hover">
                <td class="px-6 py-4 whitespace-nowrap text-sm font-medium text-gray-900">${maskPhone(displayPhone)}</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-500">${maskPhone(otherNumber)}</td>
                <td class="px-6 py-4 whitespace-nowrap">
                    <span class="px-2 inline-flex text-xs leading-5 font-semibold rounded-full ${getSmsTypeClass(record.smsType)}">
                        ${getSmsTypeText(record.smsType)}
                    </span>
                </td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-500">${formatDateTime(record.sendTime)}</td>
                <td class="px-6 py-4 text-sm text-gray-500 max-w-xs truncate">${record.contentPreview || ''}</td>
                <td class="px-6 py-4 whitespace-nowrap">
                    <span class="px-2 inline-flex text-xs leading-5 font-semibold rounded-full ${getStatusClass(record.status)}">
                        ${getStatusText(record.status)}
                    </span>
                </td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-500">
                    <button class="text-primary hover:text-primary/80 mr-3">详情</button>
                </td>
            </tr>
        `;
    }).join('');
}

/**
 * 获取短信类型样式
 */
function getSmsTypeClass(type) {
    const classMap = {
        'text': 'bg-blue-100 text-blue-800',
        'multimedia': 'bg-purple-100 text-purple-800',
        'system': 'bg-yellow-100 text-yellow-800'
    };
    return classMap[type] || 'bg-gray-100 text-gray-800';
}

/**
 * 获取短信类型文本
 */
function getSmsTypeText(type) {
    const textMap = {
        'text': '文本短信',
        'multimedia': '彩信',
        'system': '系统短信'
    };
    return textMap[type] || type;
}

/**
 * 短信分析
 */
async function analyzeSmsRecords() {
    try {
        const phoneNum = document.getElementById('sms-phone').value.trim();
        
        // 手机号验证
        if (!phoneNum) {
            alert('请输入手机号进行分析');
            return;
        }
        
        // 验证手机号格式
        if (!validatePhone(phoneNum)) {
            alert('手机号格式不正确，请输入11位数字的手机号！');
            return;
        }
        
        const params = {
            phoneNum: phoneNum,
            startDate: document.getElementById('sms-start-date').value,
            endDate: document.getElementById('sms-end-date').value,
            timeDimension: 'day'
        };
        
        const data = await API.smsRecord.analysis(params);
        
        // 检查是否有数据
        const hasData = (data.typeDistribution && data.typeDistribution.length > 0) ||
                       (data.dailyTrend && data.dailyTrend.length > 0) ||
                       (data.sendReceiveRatio && data.sendReceiveRatio.length > 0);
        
        if (!hasData) {
            alert('暂无分析数据');
            return;
        }
        
        // 显示分析视图
        document.querySelector('.sms-records-list').classList.add('hidden');
        document.querySelector('.sms-records-analysis').classList.remove('hidden');
        
        // 更新分析图表
        updateSmsAnalysisCharts(data);
    } catch (error) {
        console.error('短信分析失败:', error);
        // 只在不是因为手机号为空的情况下显示错误
        if (error.message && !error.message.includes('手机号')) {
            alert('分析失败: ' + error.message);
        }
    }
}

/**
 * 更新短信分析图表
 */
function updateSmsAnalysisCharts(data) {
    // 1. 更新短信类型分布图
    if (data.typeDistribution && data.typeDistribution.length > 0) {
        updateSmsTypeAnalysisChart(data.typeDistribution);
    }
    
    // 2. 更新每日短信趋势图
    if (data.dailyTrend && data.dailyTrend.length > 0) {
        updateDailySmsTrendChart(data.dailyTrend);
    }
    
    // 3. 更新短信发送接收比例图
    if (data.sendReceiveRatio && data.sendReceiveRatio.length > 0) {
        updateSmsSendReceiveChart(data.sendReceiveRatio);
    }
}

/**
 * 更新短信类型分析图
 */
function updateSmsTypeAnalysisChart(typeDistribution) {
    const canvas = document.getElementById('smsTypeAnalysisChart');
    if (!canvas) return;
    
    // 销毁旧图表（如果存在）
    const existingChart = Chart.getChart(canvas);
    if (existingChart) {
        existingChart.destroy();
    }
    
    const ctx = canvas.getContext('2d');
    
    const labels = typeDistribution.map(item => {
        const typeMap = {
            'text': '文本短信',
            'multimedia': '彩信',
            'system': '系统短信'
        };
        return typeMap[item.smsType] || item.smsType;
    });
    const data = typeDistribution.map(item => item.count);
    
    new Chart(ctx, {
        type: 'doughnut',
        data: {
            labels: labels,
            datasets: [{
                data: data,
                backgroundColor: ['#165DFF', '#FF7D00', '#FAAD14']
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'bottom'
                }
            }
        }
    });
}

/**
 * 更新每日短信趋势图
 */
function updateDailySmsTrendChart(dailyTrend) {
    const canvas = document.getElementById('dailySmsTrendChart');
    if (!canvas) return;
    
    // 销毁旧图表（如果存在）
    const existingChart = Chart.getChart(canvas);
    if (existingChart) {
        existingChart.destroy();
    }
    
    const ctx = canvas.getContext('2d');
    
    const labels = dailyTrend.map(item => item.dateLabel || item.date);
    const data = dailyTrend.map(item => item.count);
    
    new Chart(ctx, {
        type: 'line',
        data: {
            labels: labels,
            datasets: [{
                label: '短信数量',
                data: data,
                borderColor: '#FF7D00',
                backgroundColor: 'rgba(255, 125, 0, 0.1)',
                tension: 0.3,
                fill: true
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    beginAtZero: true,
                    ticks: {
                        stepSize: 2,
                        callback: function(value) {
                            if (Number.isInteger(value)) {
                                return value.toLocaleString();
                            }
                        }
                    }
                }
            }
        }
    });
}

/**
 * 更新短信发送接收比例图
 */
function updateSmsSendReceiveChart(sendReceiveRatio) {
    const canvas = document.getElementById('smsSendReceiveChart');
    if (!canvas) return;
    
    // 销毁旧图表（如果存在）
    const existingChart = Chart.getChart(canvas);
    if (existingChart) {
        existingChart.destroy();
    }
    
    const ctx = canvas.getContext('2d');
    
    const labels = sendReceiveRatio.map(item => item.dateLabel || item.date);
    const sentData = sendReceiveRatio.map(item => item.sentCount || 0);
    const receivedData = sendReceiveRatio.map(item => item.receivedCount || 0);
    
    new Chart(ctx, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [
                {
                    label: '发送',
                    data: sentData,
                    backgroundColor: '#165DFF'
                },
                {
                    label: '接收',
                    data: receivedData,
                    backgroundColor: '#36CFC9'
                }
            ]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                x: {
                    stacked: false
                },
                y: {
                    stacked: false,
                    beginAtZero: true,
                    ticks: {
                        stepSize: 2,
                        callback: function(value) {
                            if (Number.isInteger(value)) {
                                return value.toLocaleString();
                            }
                        }
                    }
                }
            }
        }
    });
}

/**
 * 加载用户分析数据
 */
async function loadUserAnalysisData() {
    try {
        const phoneNum = document.getElementById('user-analysis-phone').value.trim();
        if (!phoneNum) {
            alert('请输入手机号');
            return;
        }
        
        // 验证手机号格式
        if (!validatePhone(phoneNum)) {
            alert('手机号格式不正确，请输入11位数字的手机号！');
            return;
        }
        
        // 获取开始和结束时间
        const startDate = document.getElementById('user-analysis-start-date').value;
        const endDate = document.getElementById('user-analysis-end-date').value;
        
        const params = {
            phoneNum: phoneNum,
            months: 12
        };
        
        // 如果有开始和结束时间，添加到参数中
        if (startDate) {
            params.startDate = startDate;
        }
        if (endDate) {
            params.endDate = endDate;
        }
        
        const data = await API.userAnalysis.getData(params);
        
        // 检查是否有数据
        if (!data || !data.basicInfo) {
            alert(`手机号 ${phoneNum} 未查询到用户数据，请确认手机号是否正确！`);
            return;
        }
        
        // 更新用户基本信息（传递开始和结束日期）
        updateUserBasicInfo(data.basicInfo, phoneNum, startDate, endDate);
        
        // 更新图表
        updateUserAnalysisCharts(data);
    } catch (error) {
        console.error('加载用户分析数据失败:', error);
        alert('加载数据失败: ' + error.message);
    }
}

/**
 * 更新用户基本信息
 */
function updateUserBasicInfo(basicInfo, phoneNum, startDate, endDate) {
    if (!basicInfo) {
        basicInfo = {};
    }
    
    // 显示用户基本信息卡片
    const basicInfoCard = document.getElementById('user-basic-info');
    if (basicInfoCard) {
        basicInfoCard.classList.remove('hidden');
    }
    
    // 显示图表区域
    const chartsSection = document.getElementById('user-charts-section');
    if (chartsSection) {
        chartsSection.classList.remove('hidden');
    }
    
    // 更新手机号显示（不脱敏）
    document.querySelector('#user-analysis .text-lg.font-semibold').textContent = phoneNum;
    
    // 更新分析时间
    let analysisTime = '分析时间：';
    if (startDate && endDate) {
        analysisTime += `${startDate} 至 ${endDate}`;
    } else if (startDate) {
        analysisTime += `${startDate} 至今`;
    } else if (endDate) {
        analysisTime += `最早 至 ${endDate}`;
    } else {
        analysisTime += '全部时间段';
    }
    document.querySelector('#user-analysis .text-gray-500.text-sm').textContent = analysisTime;
    
    // 更新统计信息
    const statsCards = document.querySelectorAll('#user-analysis .grid.grid-cols-2.md\\:grid-cols-4 > div');
    if (statsCards.length >= 4) {
        // 当前套餐
        statsCards[0].querySelector('.font-medium').textContent = basicInfo.currentPackage || '未知套餐';
        // 本月消费
        const monthlyConsumption = basicInfo.monthlyConsumption || 0;
        statsCards[1].querySelector('.font-medium').textContent = monthlyConsumption.toFixed(2) + '元';
        // 平均每月消费
        const avgMonthlyConsumption = basicInfo.avgMonthlyConsumption || 0;
        statsCards[2].querySelector('.font-medium').textContent = avgMonthlyConsumption.toFixed(2) + '元';
        // 信用等级
        statsCards[3].querySelector('.font-medium').textContent = basicInfo.creditLevel || 'AA';
    }
}

/**
 * 更新用户分析图表
 */
function updateUserAnalysisCharts(data) {
    // 1. 更新套餐选择偏好图表
    if (data.packagePreference) {
        updatePackagePreferenceChart(data.packagePreference);
    }
    
    // 2. 更新缴费习惯分析图表
    if (data.paymentHabits && data.paymentHabits.length > 0) {
        updatePaymentHabitsChart(data.paymentHabits);
    }
    
    // 3. 更新增值业务订购列表
    if (data.valueAddedServices) {
        // 重置过滤状态为"已开通"
        currentServiceFilter = 'active';
        // 重置按钮状态
        const activeBtn = document.getElementById('service-active-btn');
        const cancelledBtn = document.getElementById('service-cancelled-btn');
        if (activeBtn && cancelledBtn) {
            activeBtn.classList.add('bg-primary/10', 'text-primary');
            activeBtn.classList.remove('text-gray-600', 'hover:bg-gray-100');
            cancelledBtn.classList.remove('bg-primary/10', 'text-primary');
            cancelledBtn.classList.add('text-gray-600', 'hover:bg-gray-100');
        }
        // 更新表格（传入null作为filterStatus，会使用当前全局过滤状态）
        updateValueAddedServicesTable(data.valueAddedServices);
    }
    
    // 4. 更新月度消费趋势图表
    if (data.consumptionTrend && data.consumptionTrend.length > 0) {
        updateConsumptionTrendChart(data.consumptionTrend);
    }
    
    // 5. 更新欠费/停机历史
    if (data.overdueHistory) {
        updateOverdueHistoryList(data.overdueHistory);
    }
}

/**
 * 更新套餐选择偏好图表
 */
function updatePackagePreferenceChart(packagePreference) {
    const canvas = document.getElementById('packagePreferenceChart');
    if (!canvas) return;
    
    // 销毁旧图表
    const existingChart = Chart.getChart(canvas);
    if (existingChart) {
        existingChart.destroy();
    }
    
    const ctx = canvas.getContext('2d');
    
    const lowPrice = packagePreference.lowPriceCount || 0;
    const mediumPrice = packagePreference.mediumPriceCount || 0;
    const highPrice = packagePreference.highPriceCount || 0;
    const total = lowPrice + mediumPrice + highPrice || 1;
    
    // 更新百分比显示
    const percentCards = document.querySelectorAll('#user-analysis .grid.grid-cols-3.gap-2 > div');
    if (percentCards.length >= 3) {
        percentCards[0].querySelector('.font-medium').textContent = `${((lowPrice / total) * 100).toFixed(0)}%`;
        percentCards[1].querySelector('.font-medium').textContent = `${((mediumPrice / total) * 100).toFixed(0)}%`;
        percentCards[2].querySelector('.font-medium').textContent = `${((highPrice / total) * 100).toFixed(0)}%`;
    }
    
    new Chart(ctx, {
        type: 'doughnut',
        data: {
            labels: ['低价套餐', '中价套餐', '高价套餐'],
            datasets: [{
                data: [lowPrice, mediumPrice, highPrice],
                backgroundColor: ['#165DFF', '#36CFC9', '#FF7D00'],
                borderWidth: 0
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            plugins: {
                legend: {
                    position: 'bottom'
                }
            },
            cutout: '65%'
        }
    });
}

/**
 * 更新缴费习惯分析图表
 */
function updatePaymentHabitsChart(paymentHabits) {
    const canvas = document.getElementById('paymentHabitsChart');
    if (!canvas) return;
    
    // 销毁旧图表
    const existingChart = Chart.getChart(canvas);
    if (existingChart) {
        existingChart.destroy();
    }
    
    const ctx = canvas.getContext('2d');
    
    // 聚合数据：按支付方式统计
    const paymentMethodMap = {};
    paymentHabits.forEach(item => {
        const method = item.paymentMethod || '其他';
        if (!paymentMethodMap[method]) {
            paymentMethodMap[method] = { count: 0, totalAmount: 0 };
        }
        paymentMethodMap[method].count += item.count || 1;
        paymentMethodMap[method].totalAmount += item.amount || 0;
    });
    
    const labels = Object.keys(paymentMethodMap);
    const counts = labels.map(key => paymentMethodMap[key].count);
    const avgAmounts = labels.map(key => (paymentMethodMap[key].totalAmount / paymentMethodMap[key].count).toFixed(2));
    
    new Chart(ctx, {
        type: 'bar',
        data: {
            labels: labels,
            datasets: [{
                label: '缴费次数',
                data: counts,
                backgroundColor: '#165DFF',
                borderRadius: 4
            }, {
                label: '平均金额(元)',
                data: avgAmounts,
                backgroundColor: '#36CFC9',
                borderRadius: 4
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    beginAtZero: true
                }
            }
        }
    });
}

/**
 * 更新增值业务订购列表
 */
function updateValueAddedServicesTable(valueAddedServices, filterStatus = null) {
    const tbody = document.querySelector('#user-analysis table tbody');
    if (!tbody) return;
    
    // 存储全部数据
    if (filterStatus === null) {
        allValueAddedServices = valueAddedServices || [];
    }
    
    // 如果传入了过滤状态，使用它；否则使用全局的过滤状态
    const activeFilter = filterStatus !== null ? filterStatus : currentServiceFilter;
    
    // 过滤数据
    const filteredServices = allValueAddedServices.filter(service => {
        return service.status === activeFilter;
    });
    
    if (!filteredServices || filteredServices.length === 0) {
        const filterText = activeFilter === 'active' ? '已开通' : '已退订';
        tbody.innerHTML = `
            <tr>
                <td colspan="5" class="px-6 py-8 text-center text-gray-500">
                    <i class="fa fa-inbox text-4xl mb-2 block text-gray-300"></i>
                    <p>暂无${filterText}的增值业务</p>
                </td>
            </tr>
        `;
        return;
    }
    
    const iconMap = {
        '彩铃': 'music',
        '云盘': 'cloud',
        '流量': 'signal',
        '国际': 'globe',
        '来电': 'phone'
    };
    
    const colorMap = {
        '彩铃': 'accent',
        '云盘': 'primary',
        '流量': 'success',
        '国际': 'warning',
        '来电': 'secondary'
    };
    
    tbody.innerHTML = filteredServices.map(service => {
        const serviceName = service.serviceName || '未知服务';
        const icon = iconMap[serviceName.substring(0, 2)] || 'star';
        const color = colorMap[serviceName.substring(0, 2)] || 'gray-500';
        const subscribeDate = service.subscribeDate || '-';
        const status = service.status || 'active';
        const statusText = status === 'active' ? '已开通' : '已退订';
        const statusClass = status === 'active' ? 'bg-green-100 text-green-800' : 'bg-gray-100 text-gray-800';
        const monthlyFee = service.monthlyFee || 0;
        
        return `
            <tr class="table-row-hover">
                <td class="px-6 py-4 whitespace-nowrap text-sm font-medium text-gray-900">
                    <div class="flex items-center gap-2">
                        <i class="fa fa-${icon} text-${color}"></i>
                        <span>${serviceName}</span>
                    </div>
                </td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-500">${subscribeDate}</td>
                <td class="px-6 py-4 whitespace-nowrap">
                    <span class="px-2 inline-flex text-xs leading-5 font-semibold rounded-full ${statusClass}">${statusText}</span>
                </td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-500">${monthlyFee}元/月</td>
                <td class="px-6 py-4 whitespace-nowrap text-sm text-gray-500">
                    <button class="text-primary hover:text-primary/80">详情</button>
                </td>
            </tr>
        `;
    }).join('');
}

/**
 * 更新月度消费趋势图表
 */
function updateConsumptionTrendChart(consumptionTrend) {
    const canvas = document.getElementById('consumptionTrendChart');
    if (!canvas) return;
    
    // 销毁旧图表
    const existingChart = Chart.getChart(canvas);
    if (existingChart) {
        existingChart.destroy();
    }
    
    const ctx = canvas.getContext('2d');
    
    const labels = consumptionTrend.map(item => item.month || '');
    const data = consumptionTrend.map(item => item.consumption || 0);
    
    new Chart(ctx, {
        type: 'line',
        data: {
            labels: labels,
            datasets: [{
                label: '消费金额(元)',
                data: data,
                borderColor: '#165DFF',
                backgroundColor: 'rgba(22, 93, 255, 0.1)',
                fill: true,
                tension: 0.3
            }]
        },
        options: {
            responsive: true,
            maintainAspectRatio: false,
            scales: {
                y: {
                    beginAtZero: false,
                    min: Math.min(...data) * 0.9
                }
            }
        }
    });
}

/**
 * 更新欠费/停机历史列表
 */
function updateOverdueHistoryList(overdueHistory) {
    const container = document.querySelector('#user-analysis .space-y-4.max-h-\\[300px\\]');
    if (!container) return;
    
    if (!overdueHistory || overdueHistory.length === 0) {
        container.innerHTML = `
            <div class="p-3 border border-gray-200 bg-gray-50 rounded-lg text-center text-gray-500">
                <i class="fa fa-check-circle text-success text-2xl mb-2 block"></i>
                <p>无欠费/停机历史记录</p>
            </div>
        `;
        return;
    }
    
    container.innerHTML = overdueHistory.map(record => {
        const type = record.type || 'overdue';
        const title = type === 'overdue' ? '欠费停机' : '余额不足提醒';
        const description = record.description || '';
        const recordDate = record.recordDate || '';
        const status = record.status || 'resolved';
        const statusText = status === 'resolved' ? '已解决' : '已处理';
        const isOverdue = type === 'overdue';
        const colorClass = isOverdue ? 'danger' : 'warning';
        const bgClass = isOverdue ? 'bg-danger/5 border-danger/20' : 'bg-warning/5 border-warning/20';
        const restoreTime = record.restoreTime || '';
        const amount = record.amount || 0;
        
        return `
            <div class="p-3 border ${bgClass} rounded-lg">
                <div class="flex justify-between items-start">
                    <div>
                        <p class="font-medium text-${colorClass}">${title}</p>
                        <p class="text-sm text-gray-600 mt-1">${recordDate} ${description}</p>
                    </div>
                    <span class="text-xs px-2 py-1 bg-${colorClass}/10 text-${colorClass} rounded-full">${statusText}</span>
                </div>
                ${isOverdue && restoreTime ? `
                <div class="mt-2 text-xs text-gray-500">
                    <p>恢复时间: ${restoreTime}</p>
                    <p>欠费金额: ${amount}元</p>
                </div>
                ` : ''}
            </div>
        `;
    }).join('');
}

/**
 * 分页辅助函数
 */
function handleCallPagination(direction) {
    const state = window.callPaginationState;
    if (!state) return;
    
    let newPage = state.currentPage;
    if (direction === 'prev' && newPage > 1) {
        newPage--;
    } else if (direction === 'next' && newPage < state.totalPages) {
        newPage++;
    } else {
        return;
    }
    
    queryCallRecords(newPage);
}

function handleSmsPagination(direction) {
    const state = window.smsPaginationState;
    if (!state) return;
    
    let newPage = state.currentPage;
    if (direction === 'prev' && newPage > 1) {
        newPage--;
    } else if (direction === 'next' && newPage < state.totalPages) {
        newPage++;
    } else {
        return;
    }
    
    querySmsRecords(newPage);
}

// 页面加载完成后初始化
document.addEventListener('DOMContentLoaded', function() {
    // 数据总览查询按钮
    const dashboardQueryBtn = document.querySelector('#dashboard-filters .btn-primary');
    if (dashboardQueryBtn) {
        dashboardQueryBtn.addEventListener('click', loadDashboardData);
    }
    
    // 通话记录查询和分析按钮
    const callQueryBtn = document.querySelector('.call-query-btn');
    if (callQueryBtn) {
        callQueryBtn.addEventListener('click', () => queryCallRecords(1));
    }
    
    const callAnalysisBtn = document.querySelector('.call-analysis-btn');
    if (callAnalysisBtn) {
        callAnalysisBtn.addEventListener('click', analyzeCallRecords);
    }
    
    // 短信记录查询和分析按钮
    const smsQueryBtn = document.querySelector('.sms-query-btn');
    if (smsQueryBtn) {
        smsQueryBtn.addEventListener('click', () => querySmsRecords(1));
    }
    
    const smsAnalysisBtn = document.querySelector('.sms-analysis-btn');
    if (smsAnalysisBtn) {
        smsAnalysisBtn.addEventListener('click', analyzeSmsRecords);
    }
    
    // 用户分析按钮
    const userAnalysisBtn = document.querySelector('.user-analysis-btn');
    if (userAnalysisBtn) {
        userAnalysisBtn.addEventListener('click', loadUserAnalysisData);
    }
    
    // 通话记录分页按钮（事件委托）
    document.addEventListener('click', function(e) {
        // 通话记录上一页
        if (e.target.closest('.call-records-list .fa-chevron-left')) {
            e.preventDefault();
            handleCallPagination('prev');
        }
        // 通话记录下一页
        else if (e.target.closest('.call-records-list .fa-chevron-right')) {
            e.preventDefault();
            handleCallPagination('next');
        }
        // 短信记录上一页
        else if (e.target.closest('.sms-records-list .fa-chevron-left')) {
            e.preventDefault();
            handleSmsPagination('prev');
        }
        // 短信记录下一页
        else if (e.target.closest('.sms-records-list .fa-chevron-right')) {
            e.preventDefault();
            handleSmsPagination('next');
        }
    });
    
    // 增值业务过滤按钮
    const serviceFilterBtns = document.querySelectorAll('.service-filter-btn');
    serviceFilterBtns.forEach(btn => {
        btn.addEventListener('click', function() {
            // 移除所有按钮的active类
            serviceFilterBtns.forEach(b => {
                b.classList.remove('active', 'bg-primary/10', 'text-primary');
                b.classList.add('text-gray-600', 'hover:bg-gray-100');
            });
            
            // 添加当前按钮的active类
            this.classList.add('active', 'bg-primary/10', 'text-primary');
            this.classList.remove('text-gray-600', 'hover:bg-gray-100');
            
            // 获取过滤状态
            const status = this.getAttribute('data-status');
            currentServiceFilter = status;
            
            // 更新表格显示
            updateValueAddedServicesTable(null, status);
        });
    });
    
    // 不自动加载数据总览，等待用户查询
    // loadDashboardData();
});
