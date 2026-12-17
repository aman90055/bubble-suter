import 'package:flutter/foundation.dart';

/// GameStatsProvider manages the user's coin and gem balances.
/// It complies with the Flutter [ChangeNotifier] Provider pattern and notifies listeners.
class GameStatsProvider extends ChangeNotifier {
  int _coins = 1000;
  int _gems = 100;

  int get coins => _coins;
  int get gems => _gems;

  /// Updates coins directly and notifies observers
  void setCoins(int value) {
    _coins = value;
    notifyListeners();
  }

  /// Updates gems directly and notifies observers
  void setGems(int value) {
    _gems = value;
    notifyListeners();
  }

  /// Credits coins and signals state updates
  void addCoins(int amount) {
    if (amount > 0) {
      _coins += amount;
      notifyListeners();
    }
  }

  /// Spends coins if sufficient, signaling updates
  bool subtractCoins(int amount) {
    if (amount > 0 && _coins >= amount) {
      _coins -= amount;
      notifyListeners();
      return true;
    }
    return false;
  }

  /// Credits gems and signals state updates
  void addGems(int amount) {
    if (amount > 0) {
      _gems += amount;
      notifyListeners();
    }
  }

  /// Spends gems if sufficient, signaling updates
  bool subtractGems(int amount) {
    if (amount > 0 && _gems >= amount) {
      _gems -= amount;
      notifyListeners();
      return true;
    }
    return false;
  }
}
