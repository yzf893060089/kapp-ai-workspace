import Foundation

/// Dynamic JSON value supporting arbitrary `channelCheckoutPayload` objects.
public enum JSONValue: Codable, Equatable, Sendable {
    case string(String)
    case int(Int64)
    case double(Double)
    case bool(Bool)
    case array([JSONValue])
    case object([String: JSONValue])
    case null

    public var stringValue: String? {
        if case .string(let value) = self {
            return value
        }
        return nil
    }

    public init(from decoder: Decoder) throws {
        let container = try decoder.singleValueContainer()
        if container.decodeNil() {
            self = .null
        } else if let boolVal = try? container.decode(Bool.self) {
            // Decode Bool before numeric types so true/false never coerce to 1/0.
            self = .bool(boolVal)
        } else if let intVal = try? container.decode(Int64.self) {
            self = .int(intVal)
        } else if let doubleVal = try? container.decode(Double.self) {
            self = .double(doubleVal)
        } else if let stringVal = try? container.decode(String.self) {
            self = .string(stringVal)
        } else if let arrayVal = try? container.decode([JSONValue].self) {
            self = .array(arrayVal)
        } else if let objectVal = try? container.decode([String: JSONValue].self) {
            self = .object(objectVal)
        } else {
            throw DecodingError.dataCorruptedError(
                in: container,
                debugDescription: "Unsupported JSON value"
            )
        }
    }

    public func encode(to encoder: Encoder) throws {
        var container = encoder.singleValueContainer()
        switch self {
        case .string(let value):
            try container.encode(value)
        case .int(let value):
            try container.encode(value)
        case .double(let value):
            try container.encode(value)
        case .bool(let value):
            try container.encode(value)
        case .array(let value):
            try container.encode(value)
        case .object(let value):
            try container.encode(value)
        case .null:
            try container.encodeNil()
        }
    }
}

/// Standard response envelope returned by `apps/server`.
public struct ApiResponse<T: Decodable & Sendable>: Decodable, Sendable {
    public let code: String
    public let message: String
    public let data: T?
    public let timestamp: String?

    public var isSuccess: Bool {
        code == "OK"
    }
}

/// Standard paginated payload returned by `apps/server`.
public struct PageResult<T: Decodable & Sendable>: Decodable, Sendable {
    public let records: [T]
    public let total: Int64
    public let page: Int
    public let pageSize: Int
}

/// Typed client error for network, HTTP, and business failures.
public enum ApiError: Error, Equatable, Sendable {
    case invalidURL(String)
    case missingUserSession
    case httpError(statusCode: Int, body: String?)
    case businessError(code: String, message: String)
    case emptyData
    case decodingError(String)
    case networkError(String)
}

extension ApiError: LocalizedError {
    public var errorDescription: String? {
        switch self {
        case .invalidURL(let url):
            return "接口地址无效：\(url)"
        case .missingUserSession:
            return "请先选择或填写当前登录用户（X-User-Id）"
        case .httpError(let statusCode, let body):
            if let body, !body.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                return "服务端响应异常（HTTP \(statusCode)）：\(body)"
            }
            return "服务端响应异常（HTTP \(statusCode)）"
        case .businessError(_, let message):
            return message
        case .emptyData:
            return "服务端返回了空数据"
        case .decodingError(let detail):
            return "响应数据解析失败：\(detail)"
        case .networkError(let detail):
            return "无法连接交易服务（请确认本地后端已启动）：\(detail)"
        }
    }
}
