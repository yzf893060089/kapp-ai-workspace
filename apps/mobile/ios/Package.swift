// swift-tools-version: 6.0
import PackageDescription

let package = Package(
    name: "KappMobile",
    platforms: [
        .iOS(.v17),
        .macOS(.v14)
    ],
    products: [
        .library(name: "KappCore", targets: ["KappCore"]),
        .library(name: "KappAppUI", targets: ["KappAppUI"])
    ],
    targets: [
        .target(
            name: "KappCore",
            path: "Sources/KappCore"
        ),
        .target(
            name: "KappAppUI",
            dependencies: ["KappCore"],
            path: "Sources/KappAppUI"
        ),
        .testTarget(
            name: "KappCoreTests",
            dependencies: ["KappCore"],
            path: "Tests/KappCoreTests"
        )
    ]
)
