import DSKit
import SwiftUI

extension View {
    /// Keeps long content readable on iPad and in landscape.
    func readableWidth(_ width: CGFloat = 720) -> some View {
        frame(maxWidth: width).frame(maxWidth: .infinity)
    }

    func screenBackground() -> some View {
        background(Color.background.ignoresSafeArea())
    }
}
