import { useCart } from '../context/CartContext';
import { ApiError } from '../api/types';
import { Notifications, useNotifications } from '../components/Notifications';

export interface Product {
  productId: string;
  name: string;
  unitPrice: number;
  availableQuantity: number;
}

interface ProductPageProps {
  product: Product;
}

/** ECART-2 T7. */
export function ProductPage({ product }: ProductPageProps) {
  const { addItem, quantityInCart } = useCart();
  const { notifications, notify } = useNotifications();

  const quantityAlreadyInCart = quantityInCart(product.productId);
  const outOfStock = product.availableQuantity === 0;
  const atStockLimit = product.availableQuantity > 0 && quantityAlreadyInCart >= product.availableQuantity;
  const disabled = outOfStock || atStockLimit;

  async function handleAddToCart() {
    try {
      const response = await addItem(product.productId);
      const updatedLine = response.items.find((item) => item.productId === product.productId);
      if (updatedLine?.message) {
        notify('info', updatedLine.message);
      } else {
        notify('success', 'Added to cart');
      }
    } catch (error) {
      if (error instanceof ApiError && error.body.code === 'INSUFFICIENT_STOCK') {
        notify('info', 'This item is out of stock.');
      } else {
        notify('info', 'Something went wrong adding this item. Please try again.');
      }
    }
  }

  return (
    <div className="product-page">
      <Notifications notifications={notifications} />
      <h1>{product.name}</h1>
      <p>{product.unitPrice.toFixed(2)}</p>
      {outOfStock && <p role="status">Out of stock</p>}
      {atStockLimit && <p role="status">Cart is at the maximum available stock for this item.</p>}
      <button type="button" onClick={handleAddToCart} disabled={disabled}>
        Add to Cart
      </button>
    </div>
  );
}
