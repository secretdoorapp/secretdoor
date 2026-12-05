import XCTest
@testable import SecretDoorCore

final class PasswordBreachTests: XCTestCase {
    func testOnlyFiveCharactersOfTheHashAreSent() {
        // SHA-1("password") = 5BAA61E4C9B93F3F0682250B6CF8331B7EE68FD8
        let parts = PasswordBreach.hashParts(of: "password")
        XCTAssertEqual(parts.prefix, "5BAA6")
        XCTAssertEqual(parts.suffix, "1E4C9B93F3F0682250B6CF8331B7EE68FD8")
    }

    func testCountsTheMatchingSuffix() {
        let suffix = "1E4C9B93F3F0682250B6CF8331B7EE68FD8"
        let other = "003D68EB55068C33ACE09247EE4C639306B"
        XCTAssertEqual(PasswordBreach.count(ofSuffix: suffix, inRangeResponse: "\(other):3\r\n\(suffix):42\r\n"), 42)
        XCTAssertEqual(PasswordBreach.count(ofSuffix: suffix.lowercased(), inRangeResponse: "\(suffix):7"), 7)
        XCTAssertEqual(PasswordBreach.count(ofSuffix: suffix, inRangeResponse: "\(other):3"), 0)
        // Padding entries have a count of zero.
        XCTAssertEqual(PasswordBreach.count(ofSuffix: suffix, inRangeResponse: "\(suffix):0"), 0)
    }

    func testAnUnexpectedAnswerIsNotTreatedAsSafe() {
        XCTAssertNil(PasswordBreach.count(ofSuffix: "AB", inRangeResponse: ""))
        XCTAssertNil(PasswordBreach.count(ofSuffix: "AB", inRangeResponse: "<html>Sign in to this Wi-Fi network</html>"))
    }
}
