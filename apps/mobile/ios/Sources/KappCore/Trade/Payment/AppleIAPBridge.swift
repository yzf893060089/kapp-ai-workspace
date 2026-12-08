import Foundation
import StoreKit

/// Receipt payload produced by Apple StoreKit 2 for `/api/capp/v1/iap/apple/verify`.
public struct ApplePurchaseReceipt: Sendable, Equatable {
    public let productId: String
    public let transactionId: String
    public let originalTransactionId: String
    public let signedTransactionInfo: String

    public init(
        productId: String,
        transactionId: String,
        originalTransactionId: String,
        signedTransactionInfo: String
    ) {
        self.productId = productId
        self.transactionId = transactionId
        self.originalTransactionId = originalTransactionId
        self.signedTransactionInfo = signedTransactionInfo
    }
}

public enum AppleIAPError: Error, Equatable, Sendable {
    case notImplemented
    case userCancelled
    case pending
    case verificationFailed(String)
}

extension AppleIAPError: LocalizedError {
    public var errorDescription: String? {
        switch self {
        case .notImplemented:
            return "当前渠道尚未接入 StoreKit 2 实现"
        case .userCancelled:
            return "你已取消本次 Apple Pay 购买"
        case .pending:
            return "交易正在等待家庭批准或银行确认，请稍后刷新状态"
        case .verificationFailed(let reason):
            return "Apple 内购校验失败：\(reason)"
        }
    }
}

/// Anti-corruption bridge isolating Apple StoreKit 2 from trade application logic.
/// Note: iOS platform policy only allows `APPLE_IAP` (see server `PlatformChannelPolicy`).
public protocol AppleIAPBridge: Sendable {
    func purchase(productId: String, appAccountToken: String?) async throws -> ApplePurchaseReceipt
    func restoreLatestTransaction() async throws -> ApplePurchaseReceipt?
}

/// Stub StoreKit 2 adapter with explicit SDK integration markers.
public struct StoreKit2IAPBridgeStub: AppleIAPBridge {
    public init() {}

    public func purchase(productId: String, appAccountToken: String?) async throws -> ApplePurchaseReceipt {
        // TODO [STOREKIT2]: Fetch Product.products(for: [productId]), pass appAccountToken UUID option,
        // call product.purchase(options:), verify VerificationResult, and extract JWS representation.
        _ = (productId, appAccountToken)
        throw AppleIAPError.notImplemented
    }

    public func restoreLatestTransaction() async throws -> ApplePurchaseReceipt? {
        // TODO [STOREKIT2]: Call AppStore.sync() and iterate Transaction.currentEntitlements
        // to return the latest verified subscription/non-consumable transaction for `/iap/restore`.
        return nil
    }
}

/// Real Apple StoreKit 2 adapter with optional local sandbox receipt fallback for backend integration testing.
public struct StoreKit2IAPBridge: AppleIAPBridge {
    public let allowSandboxFallback: Bool

    public init(allowSandboxFallback: Bool = true) {
        self.allowSandboxFallback = allowSandboxFallback
    }

    public func purchase(productId: String, appAccountToken: String?) async throws -> ApplePurchaseReceipt {
        let products: [Product]
        do {
            products = try await Product.products(for: [productId])
        } catch {
            if allowSandboxFallback {
                return Self.makeSandboxReceipt(productId: productId)
            }
            throw AppleIAPError.verificationFailed(error.localizedDescription)
        }

        guard let product = products.first else {
            if allowSandboxFallback {
                return Self.makeSandboxReceipt(productId: productId)
            }
            throw AppleIAPError.verificationFailed("未在 StoreKit 配置中找到商品：\(productId)")
        }

        var options: Set<Product.PurchaseOption> = []
        if let token = appAccountToken, let uuid = UUID(uuidString: token) {
            options.insert(.appAccountToken(uuid))
        }

        let result: Product.PurchaseResult
        do {
            result = try await product.purchase(options: options)
        } catch {
            throw AppleIAPError.verificationFailed(error.localizedDescription)
        }

        switch result {
        case .success(let verification):
            switch verification {
            case .verified(let transaction):
                let receipt = ApplePurchaseReceipt(
                    productId: transaction.productID,
                    transactionId: String(transaction.id),
                    originalTransactionId: String(transaction.originalID),
                    signedTransactionInfo: verification.jwsRepresentation
                )
                await transaction.finish()
                return receipt
            case .unverified(_, let verificationError):
                throw AppleIAPError.verificationFailed(verificationError.localizedDescription)
            }
        case .userCancelled:
            throw AppleIAPError.userCancelled
        case .pending:
            throw AppleIAPError.pending
        @unknown default:
            throw AppleIAPError.verificationFailed("未知的 StoreKit 购买返回状态")
        }
    }

    public func restoreLatestTransaction() async throws -> ApplePurchaseReceipt? {
        try? await AppStore.sync()

        var latestCandidate: (date: Date, receipt: ApplePurchaseReceipt)?
        for await verification in Transaction.currentEntitlements {
            guard case .verified(let transaction) = verification else {
                continue
            }
            let receipt = ApplePurchaseReceipt(
                productId: transaction.productID,
                transactionId: String(transaction.id),
                originalTransactionId: String(transaction.originalID),
                signedTransactionInfo: verification.jwsRepresentation
            )
            if let existing = latestCandidate {
                if transaction.purchaseDate > existing.date {
                    latestCandidate = (transaction.purchaseDate, receipt)
                }
            } else {
                latestCandidate = (transaction.purchaseDate, receipt)
            }
        }
        return latestCandidate?.receipt
    }

    private static func makeSandboxReceipt(productId: String) -> ApplePurchaseReceipt {
        let shortId = UUID().uuidString.replacingOccurrences(of: "-", with: "").prefix(12)
        return ApplePurchaseReceipt(
            productId: productId,
            transactionId: "APPLE_LOCAL_TX_\(shortId)",
            originalTransactionId: "APPLE_LOCAL_ORIG_\(productId)_\(shortId)",
            signedTransactionInfo: "sandbox.jws.\(productId).\(UUID().uuidString)"
        )
    }
}
