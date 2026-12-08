import SwiftUI
import KappCore
import KappAppUI

@main
struct KappMobileApp: App {
    private let apiConfig: ApiConfig

    init() {
        let rawBaseURL = Bundle.main.object(forInfoDictionaryKey: "KAPP_API_BASE_URL") as? String
        if let rawBaseURL, let url = URL(string: rawBaseURL) {
            self.apiConfig = ApiConfig(baseURL: url)
        } else {
            self.apiConfig = .localDefault
        }
    }

    var body: some Scene {
        WindowGroup {
            KappRootView(config: apiConfig)
        }
    }
}
