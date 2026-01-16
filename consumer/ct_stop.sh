o "=========================================="
echo "  电信数据处理系统 - 服务停止脚本"
echo "=========================================="
echo ""

# 定义进程查找函数
find_process() {
    local keyword=$1
    # 查找包含关键字的进程PID（排除grep自身）
    ps -ef | grep "$keyword" | grep -v grep | awk '{print $2}'
}

# ============================================
# 第一步：停止数据生产者
# ============================================
echo "【步骤1】停止数据生产者..."
PRODUCER_PIDS=$(find_process "producer.ProductLog")

if [ -n "$PRODUCER_PIDS" ]; then
    for pid in $PRODUCER_PIDS; do
        echo "停止生产者进程 (PID: $pid)..."
        kill $pid > /dev/null 2>&1
        # 等待进程终止
        sleep 2
        # 检查是否成功停止
        if ps -p $pid > /dev/null; then
            echo "强制终止顽固进程 (PID: $pid)..."
            kill -9 $pid > /dev/null 2>&1
        else
            echo "生产者进程 (PID: $pid) 已停止"
        fi
    done
else
    echo "未发现运行中的数据生产者进程"
fi
echo ""

# ============================================
# 第二步：停止Flume Agent
# ============================================
echo "【步骤2】停止Flume采集进程..."

# 停止通话记录Flume
FLUME_CALL_PIDS=$(find_process "flume-call.conf")
if [ -n "$FLUME_CALL_PIDS" ]; then
    for pid in $FLUME_CALL_PIDS; do
        echo "停止通话记录Flume (PID: $pid)..."
        kill $pid > /dev/null 2>&1
        sleep 2
        if ps -p $pid > /dev/null; then
            echo "强制终止通话记录Flume (PID: $pid)..."
            kill -9 $pid > /dev/null 2>&1
        else
            echo "通话记录Flume (PID: $pid) 已停止"
        fi
    done
else
    echo "未发现运行中的通话记录Flume进程"
fi

# 停止短信记录Flume
FLUME_SMS_PIDS=$(find_process "flume-sms.conf")
if [ -n "$FLUME_SMS_PIDS" ]; then
    for pid in $FLUME_SMS_PIDS; do
        echo "停止短信记录Flume (PID: $pid)..."
        kill $pid > /dev/null 2>&1
        sleep 2
        if ps -p $pid > /dev/null; then
            echo "强制终止短信记录Flume (PID: $pid)..."
            kill -9 $pid > /dev/null 2>&1
        else
            echo "短信记录Flume (PID: $pid) 已停止"
        fi
    done
else
    echo "未发现运行中的短信记录Flume进程"
fi

# 停止用户行为Flume
FLUME_USER_PIDS=$(find_process "flume-user.conf")
if [ -n "$FLUME_USER_PIDS" ]; then
    for pid in $FLUME_USER_PIDS; do
        echo "停止用户行为Flume (PID: $pid)..."
        kill $pid > /dev/null 2>&1
        sleep 2
        if ps -p $pid > /dev/null; then
            echo "强制终止用户行为Flume (PID: $pid)..."
            kill -9 $pid > /dev/null 2>&1
        else
            echo "用户行为Flume (PID: $pid) 已停止"
        fi
    done
else
    echo "未发现运行中的用户行为Flume进程"
fi
echo ""

# ============================================
# 第三步：确认停止结果
# ============================================
echo "【步骤3】验证停止结果..."
echo "剩余相关进程检查："

check_remaining() {
    local keyword=$1
    local name=$2
    remaining=$(find_process "$keyword")
    if [ -z "$remaining" ]; then
        echo "  ✅ $name: 已完全停止"
    else
        echo "  ❌ $name: 仍有残留进程 (PID: $remaining)"
    fi
}

check_remaining "producer.ProductLog" "数据生产者"
check_remaining "flume-call.conf" "通话记录Flume"
check_remaining "flume-sms.conf" "短信记录Flume"
check_remaining "flume-user.conf" "用户行为Flume"

echo ""
echo "=========================================="
echo "  停止操作完成！"
echo "=========================================="
