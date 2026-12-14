import { CartProvider } from './context/CartContext';
import { HeaderCartBadge } from './components/HeaderCartBadge';
import { ProductPage, Product } from './pages/ProductPage';

// Placeholder product until ProductService's read API is wired into this page.
const demoProduct: Product = {
  productId: '11111111-1111-1111-1111-111111111111',
  name: 'Toy car',
  unitPrice: 9.99,
  availableQuantity: 5,
};

export function App() {
  return (
    <CartProvider>
      <header>
        Cart: <HeaderCartBadge />
      </header>
      <ProductPage product={demoProduct} />
    </CartProvider>
  );
}
