import DSKit
import SwiftUI

extension DSToastMessage {
    /// What a screen says when its save failed: the store undid what was half done, so trying again is safe.
    static var saveFailed: DSToastMessage { DSToastMessage("Não foi possível salvar. Tente de novo.", style: .error) }
}

extension ServerFailure {
    /// What a screen says about it, under an empty state or in a toast (the holidays and the banks say the same).
    var message: LocalizedStringKey {
        switch self {
        case .offline: "Sem conexão. Tente de novo quando a internet voltar."
        case .server: "Não foi possível carregar. Tente de novo."
        }
    }
}

extension DSToastMessage {
    /// A refresh that failed with the list on screen: the list stays.
    static func refreshFailed(_ failure: ServerFailure) -> DSToastMessage {
        DSToastMessage(failure.message, style: .error)
    }
}
