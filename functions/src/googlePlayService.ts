import { google } from "googleapis";
import * as functions from "firebase-functions";
import { ALLOWED_PRODUCT_IDS } from "./types";

/**
 * Production package only. Arbitrary or debug package names are never accepted through an
 * environment override, because the runtime cannot reliably distinguish a production
 * environment from an isolated test environment in this project. Debug-package verification
 * would require an explicitly authorized test-environment marker mechanism (not implemented).
 */
const ALLOWED_PACKAGES = new Set<string>([
  "com.albkestrel.takvimi_per_shqiptaret"
]);

function resolvePackageName(): string {
  const fromEnv = process.env.GOOGLE_PLAY_PACKAGE_NAME?.trim();
  if (fromEnv) {
    if (!ALLOWED_PACKAGES.has(fromEnv)) {
      throw new Error("GOOGLE_PLAY_PACKAGE_NAME is not an allowed package");
    }
    return fromEnv;
  }
  return "com.albkestrel.takvimi_per_shqiptaret";
}

const PACKAGE_NAME = resolvePackageName();

/**
 * Known Google Play subscription states.
 */
export type GooglePlaySubscriptionState =
  | "SUBSCRIPTION_STATE_ACTIVE"
  | "SUBSCRIPTION_STATE_CANCELED"
  | "SUBSCRIPTION_STATE_IN_GRACE_PERIOD"
  | "SUBSCRIPTION_STATE_ON_HOLD"
  | "SUBSCRIPTION_STATE_PAUSED"
  | "SUBSCRIPTION_STATE_EXPIRED"
  | "SUBSCRIPTION_STATE_PENDING"
  | "SUBSCRIPTION_STATE_PENDING_PURCHASE_CANCELED"
  | "SUBSCRIPTION_STATE_UNSPECIFIED"
  | "SUBSCRIPTION_STATE_UNKNOWN";

export type GooglePlayAcknowledgementState =
  | "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED"
  | "ACKNOWLEDGEMENT_STATE_PENDING";

/**
 * Interface wrapping Google Play Subscription status representation.
 * `linkedPurchaseToken` is intentionally NOT exposed: it is sensitive and no current caller
 * requires it (see report §B10.3).
 */
export interface GooglePlaySubscriptionStatus {
  isValid: boolean;
  /**
   * Verified Google Play line-item product ID. This is the authoritative product identity
   * returned by Google Play (the unique allowed line item). Consumers must compare it
   * against the requested product ID; do not trust the client-supplied value alone.
   */
  productId?: string;
  orderId?: string;
  expiryTimeMillis: number;
  autoRenewing: boolean;
  subscriptionState: GooglePlaySubscriptionState;
  acknowledgementState?: GooglePlayAcknowledgementState;
  priceAmountMicros?: string;
  priceCurrencyCode?: string;
  userCancellationReason?: string;
}

interface GooglePlayLineItem {
  productId?: string;
  expiryTime?: string;
  autoRenewingPlan?: { autoRenewEnabled?: boolean | null } | null;
  latestSuccessfulOrderId?: string;
}

interface GooglePlaySubscriptionResponse {
  subscriptionState?: string;
  acknowledgementState?: string;
  latestOrderId?: string;
  linkedPurchaseToken?: string;
  lineItems?: GooglePlayLineItem[] | null;
  canceledStateContext?: { userInitiatedCancellation?: boolean } | null;
}

const ALLOWED_SUBSCRIPTION_STATES = new Set<GooglePlaySubscriptionState>([
  "SUBSCRIPTION_STATE_ACTIVE",
  "SUBSCRIPTION_STATE_CANCELED",
  "SUBSCRIPTION_STATE_IN_GRACE_PERIOD",
  "SUBSCRIPTION_STATE_ON_HOLD",
  "SUBSCRIPTION_STATE_PAUSED",
  "SUBSCRIPTION_STATE_EXPIRED",
  "SUBSCRIPTION_STATE_PENDING",
  "SUBSCRIPTION_STATE_PENDING_PURCHASE_CANCELED",
  "SUBSCRIPTION_STATE_UNSPECIFIED"
]);

function isKnownState(state: string): state is GooglePlaySubscriptionState {
  return ALLOWED_SUBSCRIPTION_STATES.has(state as GooglePlaySubscriptionState) ||
    state === "SUBSCRIPTION_STATE_UNKNOWN";
}

/**
 * Safe error categories. Raw error messages, tokens, URLs and request configuration must
 * never be propagated or logged.
 */
export type SafeErrorCategory =
  | "AUTHORIZATION_FAILURE"
  | "RESOURCE_NOT_FOUND"
  | "RATE_LIMITED"
  | "API_UNAVAILABLE"
  | "INVALID_RESPONSE"
  | "INVALID_REQUEST"
  | "UNKNOWN_FAILURE";

export function classifyError(error: any): SafeErrorCategory {
  const status = typeof error?.code === "number" ? error.code : undefined;
  const msg = typeof error?.message === "string" ? error.message.toLowerCase() : "";
  if (status === 401 || status === 403 || /permission|unauth|forbidden/.test(msg)) {
    return "AUTHORIZATION_FAILURE";
  }
  if (status === 404 || /not found|notfound/.test(msg)) {
    return "RESOURCE_NOT_FOUND";
  }
  if (status === 429 || /rate|quota/.test(msg)) {
    return "RATE_LIMITED";
  }
  if (
    status === 408 ||
    status === 500 ||
    status === 502 ||
    status === 503 ||
    status === 504 ||
    /timeout|unavailable|network|deadline/.test(msg)
  ) {
    return "API_UNAVAILABLE";
  }
  if (/empty response|missing|invalid response/.test(msg)) {
    return "INVALID_RESPONSE";
  }
  if (status === 400 || /invalid|bad request|malformed/.test(msg)) {
    return "INVALID_REQUEST";
  }
  return "UNKNOWN_FAILURE";
}

function validateToken(token: string): void {
  if (!token || typeof token !== "string" || token.trim().length === 0) {
    throw new Error("Invalid purchase token");
  }
}

/**
 * Strict RFC 3339 parser. Returns epoch milliseconds or throws a generic validation error.
 * Checks both syntax and calendar validity. No date dependency.
 */
export function parseRfc3339ToMillis(value: string): number {
  if (typeof value !== "string" || value.trim().length === 0) {
    throw new Error("Invalid subscription expiry");
  }
  const trimmed = value.trim();
  const match = trimmed.match(
    /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2}):(\d{2})(\.\d+)?(Z|([+-])(\d{2}):(\d{2}))$/
  );
  if (!match) {
    throw new Error("Invalid subscription expiry");
  }

  const year = Number(match[1]);
  const month = Number(match[2]);
  const day = Number(match[3]);
  const hour = Number(match[4]);
  const minute = Number(match[5]);
  const second = Number(match[6]);
  const frac = match[7] ? match[7].slice(1) : "";
  const offsetSign = match[8] === "Z" ? 0 : (match[9] === "-" ? -1 : 1);
  const offsetHour = match[8] === "Z" ? 0 : Number(match[10]);
  const offsetMinute = match[8] === "Z" ? 0 : Number(match[11]);

  // Component ranges
  if (month < 1 || month > 12) throw new Error("Invalid subscription expiry");
  if (hour > 23 || minute > 59 || second > 59) throw new Error("Invalid subscription expiry");
  if (offsetHour > 14 || offsetMinute > 59) throw new Error("Invalid subscription expiry");
  if (Math.abs(offsetSign * (offsetHour * 60 + offsetMinute)) > 14 * 60) {
    throw new Error("Invalid subscription expiry");
  }

  // Days in month (leap-year aware)
  const isLeap = (year % 4 === 0 && year % 100 !== 0) || year % 400 === 0;
  const daysInMonth = [31, isLeap ? 29 : 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31][month - 1];
  if (day < 1 || day > daysInMonth) throw new Error("Invalid subscription expiry");

  // RFC 3339 allows arbitrary fractional-second precision, while epoch
  // milliseconds hold three digits. Truncate instead of rounding: rounding
  // .9999 to 1000ms carries into the next second and fails the round-trip
  // calendar check below.
  const fracMs = frac ? Number((frac + "000").slice(0, 3)) : 0;
  if (!Number.isFinite(fracMs)) throw new Error("Invalid subscription expiry");

  const offsetMs = offsetSign * (offsetHour * 60 + offsetMinute) * 60 * 1000;
  const epochMs = Date.UTC(year, month - 1, day, hour, minute, second, fracMs) - offsetMs;

  if (!Number.isFinite(epochMs) || epochMs <= 0) {
    throw new Error("Invalid subscription expiry");
  }

  // Round-trip calendar validity: Date.UTC must not have rolled over.
  const shifted = new Date(epochMs + offsetMs);
  if (
    shifted.getUTCFullYear() !== year ||
    shifted.getUTCMonth() !== month - 1 ||
    shifted.getUTCDate() !== day ||
    shifted.getUTCHours() !== hour ||
    shifted.getUTCMinutes() !== minute ||
    shifted.getUTCSeconds() !== second
  ) {
    throw new Error("Invalid subscription expiry");
  }

  return epochMs;
}

/**
 * Narrow structural interface for the Google Play publisher client. Avoids broad `any`.
 */
interface GooglePlayPublisherClient {
  purchases: {
    subscriptionsv2: {
      get(params: { packageName: string; token: string }): Promise<{ data?: GooglePlaySubscriptionResponse }>;
    };
    subscriptions: {
      acknowledge(params: {
        packageName: string;
        subscriptionId: string;
        token: string;
        requestBody: Record<string, unknown>;
      }): Promise<unknown>;
    };
  };
}

interface GooglePlayLineItem {
  productId?: string;
  expiryTime?: string;
  autoRenewingPlan?: { autoRenewEnabled?: boolean | null } | null;
  latestSuccessfulOrderId?: string;
}

interface GooglePlaySubscriptionResponse {
  subscriptionState?: string;
  acknowledgementState?: string;
  latestOrderId?: string;
  lineItems?: GooglePlayLineItem[] | null;
  canceledStateContext?: { userInitiatedCancellation?: boolean } | null;
}

/**
 * Service for communicating securely with the Google Play Developer API (v3 / purchases.subscriptionsv2).
 */
export class GooglePlayDeveloperService {
  private clientFactory: (() => Promise<GooglePlayPublisherClient>) | null;
  private androidPublisherPromise: Promise<GooglePlayPublisherClient> | null = null;

  constructor(clientFactory?: () => Promise<GooglePlayPublisherClient>) {
    this.clientFactory = clientFactory || null;
  }

  private async getClient(): Promise<GooglePlayPublisherClient> {
    if (!this.androidPublisherPromise) {
      const factory = this.clientFactory;
      const promise = factory
        ? factory()
        : (async () => {
            const auth = new google.auth.GoogleAuth({
              scopes: ["https://www.googleapis.com/auth/androidpublisher"]
            });
            const authClient = await auth.getClient();
            // Upstream googleapis typing does not accept the full AuthClient union returned by
            // GoogleAuth.getClient(); this single confined cast is the narrow adapter boundary.
            return google.androidpublisher({
              version: "v3",
              auth: authClient as any
            }) as unknown as GooglePlayPublisherClient;
          })();
      this.androidPublisherPromise = promise.catch((error: any) => {
        this.androidPublisherPromise = null;
        const category = classifyError(error);
        functions.logger.error("Google Play client initialization failed", { category });
        throw new Error("Google Play client initialization failed");
      });
    }
    return this.androidPublisherPromise;
  }

  /**
   * Queries Google Play Developer API purchases.subscriptionsv2 for authoritative subscription state.
   */
  async getSubscriptionState(
    token: string,
    expectedProductId?: string
  ): Promise<GooglePlaySubscriptionStatus> {
    validateToken(token);

    const publisher = await this.getClient();

    let response: { data?: GooglePlaySubscriptionResponse };
    try {
      response = await publisher.purchases.subscriptionsv2.get({
        packageName: PACKAGE_NAME,
        token: token.trim()
      });
    } catch (error: any) {
      const category = classifyError(error);
      functions.logger.error("Failed to query Google Play Developer API", { category });
      throw new Error("Google Play API verification failed");
    }

    if (!response || !response.data) {
      throw new Error("Empty response from Google Play Developer API");
    }
    const data = response.data;

    // Validate line items: non-empty array, matching allowed product, unambiguous.
    const lineItems = Array.isArray(data.lineItems) ? data.lineItems : [];
    if (lineItems.length === 0) {
      throw new Error("Missing subscription line items");
    }

    const allowedItems = lineItems.filter(
      (item): item is GooglePlayLineItem =>
        !!item && typeof item.productId === "string" && ALLOWED_PRODUCT_IDS.has(item.productId)
    );

    if (allowedItems.length === 0) {
      throw new Error("No allowed product in subscription line items");
    }
    if (allowedItems.length > 1) {
      throw new Error("Ambiguous subscription line items");
    }

    const lineItem = allowedItems[0];

    if (expectedProductId && lineItem.productId !== expectedProductId) {
      throw new Error("Subscription product mismatch");
    }

    // Expiry validation (strict RFC 3339).
    if (!lineItem.expiryTime || typeof lineItem.expiryTime !== "string") {
      throw new Error("Missing subscription expiry");
    }
    let expiryTimeMillis: number;
    try {
      expiryTimeMillis = parseRfc3339ToMillis(lineItem.expiryTime);
    } catch {
      throw new Error("Invalid subscription expiry");
    }

    const rawState =
      typeof data.subscriptionState === "string" && data.subscriptionState.length > 0
        ? data.subscriptionState
        : "SUBSCRIPTION_STATE_UNSPECIFIED";

    const subscriptionState: GooglePlaySubscriptionState = isKnownState(rawState)
      ? (rawState as GooglePlaySubscriptionState)
      : "SUBSCRIPTION_STATE_UNKNOWN";

    const ackRaw = typeof data.acknowledgementState === "string" ? data.acknowledgementState : "";
    const acknowledgementState: GooglePlayAcknowledgementState | undefined =
      ackRaw === "ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED" ||
        ackRaw === "ACKNOWLEDGEMENT_STATE_PENDING"
        ? (ackRaw as GooglePlayAcknowledgementState)
        : undefined;

    // Auto-renewal must come from autoRenewEnabled, not mere plan presence.
    const autoRenewing = lineItem.autoRenewingPlan?.autoRenewEnabled === true;

    const isValid =
      (subscriptionState === "SUBSCRIPTION_STATE_ACTIVE" ||
        subscriptionState === "SUBSCRIPTION_STATE_CANCELED" ||
        subscriptionState === "SUBSCRIPTION_STATE_IN_GRACE_PERIOD") &&
      expiryTimeMillis > Date.now();

    const orderId =
      typeof lineItem.latestSuccessfulOrderId === "string" && lineItem.latestSuccessfulOrderId.length > 0
        ? lineItem.latestSuccessfulOrderId
        : typeof data.latestOrderId === "string"
          ? data.latestOrderId
          : undefined;

    const userCancellationReason = data.canceledStateContext?.userInitiatedCancellation
      ? "USER_INITIATED"
      : undefined;

    return {
      isValid,
      productId: lineItem.productId,
      orderId,
      expiryTimeMillis,
      autoRenewing,
      subscriptionState,
      acknowledgementState,
      userCancellationReason
    };
  }

  /**
   * Acknowledges a subscription purchase with Google Play if required by server.
   * Throws on failure so callers can distinguish success from failure.
   */
  async acknowledgeSubscription(
    packageName: string,
    subscriptionId: string,
    token: string
  ): Promise<void> {
    if (packageName !== PACKAGE_NAME) {
      throw new Error("Package name mismatch");
    }
    if (!subscriptionId || subscriptionId.trim().length === 0) {
      throw new Error("Invalid subscription id");
    }
    validateToken(token);

    const publisher = await this.getClient();
    try {
      await publisher.purchases.subscriptions.acknowledge({
        packageName,
        subscriptionId,
        token: token.trim(),
        requestBody: {}
      });
    } catch (error: any) {
      const category = classifyError(error);
      functions.logger.warn("Subscription acknowledge notice", { category });
      throw new Error("Subscription acknowledgement failed");
    }
  }
}
