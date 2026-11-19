package app.relay.chat.data;

/**
 * Per-message usage and compute telemetry for local analytics and CSV export.
 */
public final class UsageLog {
    public long id;
    public long timestamp;
    public String modelId = "";
    public String modelName = "";
    public boolean isFreeTier = true;
    public int inputTokens;
    public int outputTokens;
    public int reasoningTokens;
    public double estimatedCostUsd;

    public UsageLog() {}

    public UsageLog(long timestamp, String modelId, String modelName, boolean isFreeTier,
                    int inputTokens, int outputTokens, int reasoningTokens, double estimatedCostUsd) {
        this.timestamp = timestamp;
        this.modelId = modelId == null ? "" : modelId;
        this.modelName = modelName == null ? "" : modelName;
        this.isFreeTier = isFreeTier;
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.reasoningTokens = reasoningTokens;
        this.estimatedCostUsd = estimatedCostUsd;
    }
}
