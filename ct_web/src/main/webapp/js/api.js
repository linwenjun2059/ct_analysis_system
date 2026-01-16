/**
 * API 调用工具类
 */
const API = {
    // 基础路径
    BASE_PATH: '',

    /**
     * 通用请求方法
     */
    request: async function(url, params = {}) {
        try {
            const queryString = Object.keys(params)
                .filter(key => params[key] !== null && params[key] !== undefined && params[key] !== '')
                .map(key => `${encodeURIComponent(key)}=${encodeURIComponent(params[key])}`)
                .join('&');
            
            const fullUrl = queryString ? `${url}?${queryString}` : url;
            
            const response = await fetch(fullUrl, {
                method: 'GET',
                headers: {
                    'Content-Type': 'application/json',
                }
            });

            if (!response.ok) {
                throw new Error(`HTTP error! status: ${response.status}`);
            }

            const result = await response.json();
            
            if (result.code !== 200) {
                throw new Error(result.message || '请求失败');
            }

            return result.data;
        } catch (error) {
            console.error('API请求失败:', error);
            throw error;
        }
    },

    /**
     * 数据总览 API
     */
    dashboard: {
        getData: function(statDate) {
            return API.request('dashboard/getData.do', { statDate });
        }
    },

    /**
     * 通话记录 API
     */
    callRecord: {
        query: function(params) {
            return API.request('callRecord/query.do', params);
        },
        analysis: function(params) {
            return API.request('callRecord/analysis.do', params);
        }
    },

    /**
     * 短信记录 API
     */
    smsRecord: {
        query: function(params) {
            return API.request('smsRecord/query.do', params);
        },
        analysis: function(params) {
            return API.request('smsRecord/analysis.do', params);
        }
    },

    /**
     * 用户分析 API
     */
    userAnalysis: {
        getData: function(params) {
            return API.request('userAnalysis/getData.do', params);
        }
    }
};

