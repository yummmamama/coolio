import unittest

from app import safe_calculate


class CalculatorTests(unittest.TestCase):
    def test_basic_arithmetic(self):
        self.assertEqual(safe_calculate("2 + 3 * 4"), 14)
        self.assertEqual(safe_calculate("(10 - 4) / 2"), 3)

    def test_power_limit(self):
        self.assertEqual(safe_calculate("2 ** 8"), 256)
        with self.assertRaises(ValueError):
            safe_calculate("2 ** 100")

    def test_rejects_code(self):
        with self.assertRaises(ValueError):
            safe_calculate("__import__('os').system('whoami')")

    def test_rejects_boolean(self):
        with self.assertRaises(ValueError):
            safe_calculate("True + 2")


if __name__ == "__main__":
    unittest.main()
